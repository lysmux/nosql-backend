namespace DeliveryService;

model User {
  userId: uuid;
  name: string;
  email: email;
  courierModeEnabled: boolean;
  createdAt: utcDateTime;
}
model CourierModeRequest { enabled: boolean; }
@doc("Страница пользователей")
model UserPage {
  items: User[];
  @doc("Курсор продолжения поиска. Не задан, если продолжения нет")
  nextCursor?: string;
}
