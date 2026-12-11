using TypeSpec.Http;
namespace DeliveryService;

@tag("Пользователи")
namespace Users {
  @get @route("/admin/users")
  @doc("Список пользователей для просмотра их действий. Без поиска сортировка userId ASC; при поиске по началу имени — нормализованное имя ASC, userId ASC")
  op list(
    @query @minValue(1) @maxValue(100) size?: int32 = 20,
    @query @doc("nextCursor предыдущей страницы для поиска. Для первой страницы не передаётся") cursor?: string,
    @query @maxLength(254) @doc("Начало имени без учёта регистра, полный email или UUID") query?: string,
  ): UserPage | BadRequest | Unauthorized | InfrastructureError;

  @get @route("/admin/users/{userId}")
  @doc("Профиль указанного пользователя")
  op read(@path userId: uuid): User | Unauthorized | NotFound | InfrastructureError;

  @get @route("/users/me")
  @doc("Профиль текущего пользователя")
  op me(): User | AuthError | InfrastructureError;

  @put @route("/users/me/courier-mode")
  @doc("Включает или выключает режим курьера у текущего пользователя. Повторная установка того же значения допустима")
  op setCourierMode(@body body: CourierModeRequest): User | BadRequest | AuthError | CourierModeConflict | InfrastructureError;
}
