import apiClient from "./client";

export async function saveGithubToken(githubToken) {
  const { data } = await apiClient.post("/settings/github-token", { githubToken });
  return data;
}

export async function fetchSyncedRepositories() {
  const { data } = await apiClient.get("/settings/synced-repositories");
  return data;
}

export async function triggerRepositorySync() {
  const { data } = await apiClient.post("/settings/sync");
  return data;
}

export async function fetchWhatHappensNext() {
  const { data } = await apiClient.get("/settings/what-happens-next");
  return data;
}
