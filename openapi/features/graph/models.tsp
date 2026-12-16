namespace DeliveryService;

model GraphSyncResult {
  verticesProcessed: int64;
  edgesProcessed: int64;
  batches: int64;
  elapsedMillis: int64;
}

model GraphCycle {
  @doc("Число направленных рёбер в цикле")
  length: int32;
  @doc("Внешние идентификаторы вершин в порядке обхода. Первая вершина повторяется в конце.")
  path: string[];
}

model VertexBetweenness {
  @doc("Внешний идентификатор вершины в графе")
  externalId: string;
  @doc("Ненормированная центральность по посредничеству для направленных зависимостей")
  score: float64;
}
