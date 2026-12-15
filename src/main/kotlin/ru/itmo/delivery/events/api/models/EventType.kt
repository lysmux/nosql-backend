package ru.itmo.delivery.events.api.models

enum class EventType(val objectType: EventObjectType) {
    ORDER_CREATED(EventObjectType.ORDER),
    ORDER_PREPARATION_STARTED(EventObjectType.ORDER),
    ORDER_MARKED_READY(EventObjectType.ORDER),
    ORDER_PICKED_UP(EventObjectType.ORDER),
    ORDER_DELIVERED(EventObjectType.ORDER),
    ORDER_CANCELLED(EventObjectType.ORDER),
    ORDER_STATUS_CHANGED(EventObjectType.ORDER),
    RESTAURANT_CREATED(EventObjectType.RESTAURANT),
    RESTAURANT_UPDATED(EventObjectType.RESTAURANT),
    MENU_ITEM_CREATED(EventObjectType.MENU_ITEM),
    MENU_ITEM_UPDATED(EventObjectType.MENU_ITEM),
    MENU_ITEM_ARCHIVED(EventObjectType.MENU_ITEM),
    USER_REGISTERED(EventObjectType.USER),
    COURIER_MODE_CHANGED(EventObjectType.USER),
}
