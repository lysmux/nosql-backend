using TypeSpec.Http;
namespace DeliveryService;

@route("/admin/events")
@tag("События")
namespace Events {
  @get @route("/event-types")
  @doc("Справочник всех поддерживаемых типов действий для выбора eventType")
  op listEventTypes(): string[] | Unauthorized | InfrastructureError;

  @get @route("/object-types")
  @doc("Справочник всех поддерживаемых типов объектов для выбора objectType")
  op listObjectTypes(): string[] | Unauthorized | InfrastructureError;

  @get @route("/objects/{objectType}/{objectId}")
  @doc("Действия пользователей над объектом за период в обратном хронологическом порядке: occurredAt DESC, eventId DESC. Доступно любому пользователю с действующей сессией. Пагинация через nextCursor.")
  op byObject(@path objectType: string, @path objectId: uuid, ...EventPeriod):
    EventPage | BadRequest | Unauthorized | InfrastructureError;

  @get @route("/users/{userId}")
  @doc("Действия, совершённые указанным пользователем, за период: occurredAt DESC, eventId DESC. История любого пользователя доступна всем пользователям с действующей сессией. Пагинация через nextCursor.")
  op byUser(@path userId: uuid, ...EventPeriod):
    EventPage | BadRequest | Unauthorized | InfrastructureError;

  @get @route("/types/{eventType}")
  @doc("Действия заданного типа за период по всем объектам и пользователям: occurredAt DESC, eventId DESC. Доступно любому пользователю с действующей сессией. Пагинация через nextCursor.")
  op byType(@path eventType: string, ...EventPeriod):
    EventPage | BadRequest | Unauthorized | InfrastructureError;
}
