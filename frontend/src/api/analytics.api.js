import apiClient from "./client";

export async function fetchAnalyticsRepositories() {
  const { data } = await apiClient.get("/analytics/repositories");
  return data;
}

export async function fetchRepositoryAnalytics(repositoryId) {
  const { data } = await apiClient.get(`/analytics/repositories/${repositoryId}`);
  return data;
}
