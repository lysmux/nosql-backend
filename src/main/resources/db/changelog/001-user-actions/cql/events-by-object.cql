CREATE TABLE IF NOT EXISTS events_by_object (
    event_id uuid,
    occurred_at timestamp,
    user_id uuid,
    object_type text,
    object_id uuid,
    event_type text,
    payload_json text,
    event_date date,
    hash_bucket int,
    PRIMARY KEY ((object_type, object_id, event_date, hash_bucket), occurred_at, event_id)
) WITH CLUSTERING ORDER BY (occurred_at DESC, event_id DESC);
