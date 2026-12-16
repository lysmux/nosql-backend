using TypeSpec.Http;
namespace DeliveryService;

@tag("Граф доставки")
@route("/admin/graph")
namespace Graph {
  @post @route("/sync")
  @doc("Обновляет проекцию MongoDB в JanusGraph. Возвращает число обработанных вершин и рёбер, включая уже существующие.")
  op sync(
    @query @minValue(1) @maxValue(500) @doc("Число документов MongoDB на страницу") batchSize?: int32 = 100,
  ): GraphSyncResult | BadRequest | Unauthorized | InfrastructureError;

  @get @route("/cycles")
  @doc("Простые направленные циклы зависимостей. Один цикл возвращается один раз, независимо от начальной вершины.")
  op cycles(
    @query @minValue(1) @maxValue(12) @doc("Максимальное число рёбер в цикле включительно") maxLength?: int32 = 6,
  ): GraphCycle[] | BadRequest | Unauthorized | InfrastructureError;

  @get @route("/betweenness")
  @doc("Вершины графа зависимостей по убыванию центральности. При равных значениях порядок определяется externalId.")
  op betweenness(
    @query @minValue(1) @maxValue(100) @doc("Максимальное число вершин в ответе") limit?: int32 = 10,
  ): VertexBetweenness[] | BadRequest | Unauthorized | InfrastructureError;
}
