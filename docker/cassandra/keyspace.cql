CREATE KEYSPACE IF NOT EXISTS delivery
WITH replication = {'class': 'NetworkTopologyStrategy', 'datacenter1': 1};
