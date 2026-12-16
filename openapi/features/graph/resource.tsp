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
}
