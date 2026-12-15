namespace DeliveryService;

enum ScyllaConsistency {
  QUORUM,
  ALL,
}

model ScyllaConsistencySettings {
  consistency: ScyllaConsistency;
}
