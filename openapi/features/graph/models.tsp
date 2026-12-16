namespace DeliveryService;

model GraphSyncResult {
  verticesProcessed: int64;
  edgesProcessed: int64;
  batches: int64;
  elapsedMillis: int64;
}
