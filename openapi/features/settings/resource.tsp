using TypeSpec.Http;

namespace DeliveryService;

@route("/admin/settings")
@tag("Настройки приложения")
namespace Settings {
  @get @route("/scylla-consistency")
  @doc("Текущий режим consistency для запросов к ScyllaDB")
  op getScyllaConsistency(): ScyllaConsistencySettings | Unauthorized | InfrastructureError;

  @put @route("/scylla-consistency")
  @doc("Изменяет режим consistency для новых запросов к ScyllaDB. Значение хранится только до перезапуска приложения")
  op setScyllaConsistency(@body body: ScyllaConsistencySettings): ScyllaConsistencySettings | Unauthorized | InfrastructureError;
}
