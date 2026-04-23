import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";

import {
  fetchSyncedRepositories,
  fetchWhatHappensNext,
  saveGithubToken,
  triggerRepositorySync,
} from "@/api/settings.api";
import { useAuth } from "@/context/AuthContext";

const tokenGuideLink = "https://github.com/settings/tokens?type=beta";

function SettingsPage() {
  const [tokenInput, setTokenInput] = useState("");
  const [feedback, setFeedback] = useState("");
  const queryClient = useQueryClient();
  const { user, refreshProfile } = useAuth();

  const reposQuery = useQuery({
    queryKey: ["synced-repositories"],
    queryFn: fetchSyncedRepositories,
  });

  const nextStepsQuery = useQuery({
    queryKey: ["what-happens-next"],
    queryFn: fetchWhatHappensNext,
  });

  const saveTokenMutation = useMutation({
    mutationFn: saveGithubToken,
    onSuccess: async (res) => {
      setFeedback(res.message);
      setTokenInput("");
      await refreshProfile();
      queryClient.invalidateQueries({ queryKey: ["synced-repositories"] });
    },
    onError: (err) => {
      setFeedback(err?.response?.data?.message || "Unable to connect token");
    },
  });

  const syncMutation = useMutation({
    mutationFn: triggerRepositorySync,
    onSuccess: (res) => {
      setFeedback(`Sync completed: ${res.repositoriesSynced} repos synced.`);
      queryClient.invalidateQueries({ queryKey: ["synced-repositories"] });
      queryClient.invalidateQueries({ queryKey: ["dashboard"] });
      queryClient.invalidateQueries({ queryKey: ["analytics-repositories"] });
    },
    onError: (err) => {
      setFeedback(err?.response?.data?.message || "Sync failed");
    },
  });

  return (
    <div className="space-y-6 animate-enter">
      <section className="hero-panel">
        <p className="eyebrow">Settings</p>
        <h2 className="text-2xl md:text-3xl font-semibold">GitHub integration and sync control</h2>
      </section>

      <section className="panel p-4 md:p-6 space-y-4">
        <h3 className="text-lg font-medium">GitHub integration</h3>
        <label htmlFor="github-token" className="field-label">GitHub personal access token</label>
        <input
          id="github-token"
          type="password"
          className="field-input"
          placeholder="ghp_xxxxxxxxx"
          value={tokenInput}
          onChange={(event) => setTokenInput(event.target.value)}
        />
        <p className="text-sm text-[var(--text-muted)]">
          Need one? <a href={tokenGuideLink} target="_blank" rel="noreferrer" className="text-[var(--accent-main)]">Generate a GitHub token</a>.
        </p>
        <div className="flex flex-wrap gap-3">
          <button
            type="button"
            className="btn-primary"
            onClick={() => saveTokenMutation.mutate(tokenInput)}
            disabled={!tokenInput || saveTokenMutation.isPending}
          >
            {saveTokenMutation.isPending ? "Saving..." : "Add GitHub token"}
          </button>
          <button
            type="button"
            className="btn-secondary"
            onClick={() => syncMutation.mutate()}
            disabled={syncMutation.isPending}
          >
            {syncMutation.isPending ? "Syncing..." : "Sync repositories now"}
          </button>
        </div>
        <p className="text-sm text-[var(--text-muted)]">
          Connection status: {user?.githubConnected ? "Connected" : "Not connected"}
        </p>
        {feedback && <p className="text-sm text-emerald-300">{feedback}</p>}
      </section>

      <section className="panel p-4 md:p-6">
        <h3 className="text-lg font-medium">Synced repositories</h3>
        <p className="text-sm text-[var(--text-muted)] mb-4">Recent repositories currently synced in your workspace</p>
        <div className="space-y-2">
          {(reposQuery.data || []).map((repo) => (
            <article key={repo.id} className="metric-mini flex items-center justify-between">
              <div>
                <p className="font-medium">{repo.fullName}</p>
                <p className="text-xs text-[var(--text-muted)]">Last sync: {repo.lastSyncedAt ? new Date(repo.lastSyncedAt).toLocaleString() : "Pending"}</p>
              </div>
              <a href={repo.htmlUrl} target="_blank" rel="noreferrer" className="text-sm text-[var(--accent-main)]">Open</a>
            </article>
          ))}
          {!reposQuery.data?.length && <p className="text-sm text-[var(--text-muted)]">No repositories synced yet.</p>}
        </div>
      </section>

      <section className="panel p-4 md:p-6">
        <h3 className="text-lg font-medium">What happens next</h3>
        <div className="grid gap-3 md:grid-cols-3 mt-4">
          <article className="metric-mini">
            <p className="text-xs uppercase text-[var(--text-muted)]">Repository sync</p>
            <strong>Repository Sync</strong>
            <p className="text-sm mt-1">{nextStepsQuery.data?.repositorySync || "Repositories sync on demand and scheduler interval."}</p>
          </article>
          <article className="metric-mini">
            <p className="text-xs uppercase text-[var(--text-muted)]">Data collection</p>
            <strong>Data Collection</strong>
            <p className="text-sm mt-1">{nextStepsQuery.data?.dataCollection || "Commit, PR and issue data is normalized in MySQL."}</p>
          </article>
          <article className="metric-mini">
            <p className="text-xs uppercase text-[var(--text-muted)]">Real-time analysing</p>
            <strong>Real-Time Analysing</strong>
            <p className="text-sm mt-1">{nextStepsQuery.data?.realTimeAnalysing || "Dashboards are recalculated from latest sync snapshots."}</p>
          </article>
        </div>
      </section>

      <section className="panel p-4 md:p-6">
        <h3 className="text-lg font-medium">How to create a GitHub token</h3>
        <ol className="list-decimal pl-5 space-y-1 text-sm text-[var(--text-muted)]">
          <li>Open GitHub Settings and navigate to Developer settings.</li>
          <li>Choose Personal access tokens and click Generate new token.</li>
          <li>Grant repository read permissions for commits, pull requests, and issues.</li>
          <li>Copy the generated token and add it above in this settings page.</li>
        </ol>
      </section>
    </div>
  );
}

export default SettingsPage;
