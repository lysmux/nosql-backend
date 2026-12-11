namespace DeliveryService;

@doc("Сохранённое действие пользователя")
model UserAction {
  @doc("Идентификатор события")
  eventId: uuid;
  @doc("Время действия в UTC")
  occurredAt: utcDateTime;
  @doc("Пользователь, совершивший действие")
  userId: uuid;
  @doc("Тип объекта из справочника типов объектов")
  objectType: string;
  @doc("Идентификатор объекта, над которым совершено действие")
  objectId: uuid;
  @doc("Тип действия из справочника типов действий")
  eventType: string;
  @doc("Данные действия зависят от eventType. Если дополнительных данных нет, значение равно null.")
  payload: {} | null;
}

@doc("Страница событий в обратном хронологическом порядке")
model EventPage {
  items: UserAction[];
  @doc("Курсор следующей страницы. Отсутствует, если продолжения нет")
  nextCursor?: string;
}

model EventPeriod {
  @doc("Начало периода включительно. Длительность периода не более 31 суток")
  @TypeSpec.Http.query from: utcDateTime;
  @doc("Конец периода исключительно")
  @TypeSpec.Http.query until: utcDateTime;
  @doc("Количество событий на странице: от 1 до 100, по умолчанию 50")
  @TypeSpec.Http.query @minValue(1) @maxValue(100) size?: int32 = 50;
  @doc("Курсор из nextCursor предыдущей страницы. Для первой страницы не передаётся")
  @TypeSpec.Http.query cursor?: string;
}
