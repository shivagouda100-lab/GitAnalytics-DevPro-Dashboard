import { useEffect, useMemo, useState } from "react";
import { useQuery } from "@tanstack/react-query";
import {
  Bar,
  BarChart,
  CartesianGrid,
  Line,
  LineChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from "recharts";

import { fetchAnalyticsRepositories, fetchRepositoryAnalytics } from "@/api/analytics.api";

function AnalyticsPage() {
  const [selectedRepoId, setSelectedRepoId] = useState("");

  const reposQuery = useQuery({
    queryKey: ["analytics-repositories"],
    queryFn: fetchAnalyticsRepositories,
  });

  useEffect(() => {
    if (!selectedRepoId && reposQuery.data?.length) {
      setSelectedRepoId(String(reposQuery.data[0].id));
    }
  }, [reposQuery.data, selectedRepoId]);

  const analyticsQuery = useQuery({
    queryKey: ["repository-analytics", selectedRepoId],
    queryFn: () => fetchRepositoryAnalytics(selectedRepoId),
    enabled: Boolean(selectedRepoId),
  });

  const repoOptions = useMemo(() => reposQuery.data || [], [reposQuery.data]);
  const analytics = analyticsQuery.data;

  return (
    <div className="space-y-6 animate-enter">
      <section className="hero-panel">
        <p className="eyebrow">Repository Analytics</p>
        <h2 className="text-2xl md:text-3xl font-semibold">Identify top contributors and pull request bottlenecks</h2>
      </section>

      <section className="panel p-4 md:p-6">
        <label htmlFor="repository-select" className="field-label">Select repository</label>
        <select
          id="repository-select"
          className="field-input mt-2 max-w-lg"
          value={selectedRepoId}
          onChange={(event) => setSelectedRepoId(event.target.value)}
        >
          {!repoOptions.length && <option value="">No synced repositories found</option>}
          {repoOptions.map((repo) => (
            <option key={repo.id} value={repo.id}>{repo.fullName}</option>
          ))}
        </select>
      </section>

      {analyticsQuery.isLoading ? (
        <div className="panel p-8">Loading analytics...</div>
      ) : analytics ? (
        <>
          <section className="grid gap-4 xl:grid-cols-2">
            <article className="panel p-4 md:p-6">
              <h3 className="text-lg font-medium">Commit trends</h3>
              <p className="text-sm text-[var(--text-muted)] mb-4">Weekly commit momentum for the selected repository</p>
              <div className="h-72">
                <ResponsiveContainer width="100%" height="100%">
                  <LineChart data={analytics.commitTrends || []}>
                    <CartesianGrid strokeDasharray="4 4" stroke="rgba(255,255,255,0.1)" />
                    <XAxis dataKey="label" tick={{ fill: "#b8b5ad", fontSize: 11 }} />
                    <YAxis tick={{ fill: "#b8b5ad", fontSize: 11 }} />
                    <Tooltip />
                    <Line type="monotone" dataKey="value" stroke="#f2a900" strokeWidth={2.5} dot={false} />
                  </LineChart>
                </ResponsiveContainer>
              </div>
            </article>

            <article className="panel p-4 md:p-6">
              <h3 className="text-lg font-medium">Top contributors</h3>
              <p className="text-sm text-[var(--text-muted)] mb-4">Contributor performance for identifying top performers</p>
              <div className="h-72">
                <ResponsiveContainer width="100%" height="100%">
                  <BarChart data={analytics.topContributors || []}>
                    <CartesianGrid strokeDasharray="4 4" stroke="rgba(255,255,255,0.1)" />
                    <XAxis dataKey="contributor" tick={{ fill: "#b8b5ad", fontSize: 11 }} />
                    <YAxis tick={{ fill: "#b8b5ad", fontSize: 11 }} />
                    <Tooltip />
                    <Bar dataKey="commits" fill="#2dd4bf" radius={[6, 6, 0, 0]} />
                  </BarChart>
                </ResponsiveContainer>
              </div>
            </article>
          </section>

          <section className="panel p-4 md:p-6">
            <h3 className="text-lg font-medium">Pull request statistics</h3>
            <p className="text-sm text-[var(--text-muted)] mb-4">Open, merged, closed and average review time</p>
            <div className="grid gap-4 md:grid-cols-4">
              <article className="metric-mini">
                <p>Open</p>
                <strong>{analytics.pullRequestStats?.open ?? 0}</strong>
              </article>
              <article className="metric-mini">
                <p>Merged</p>
                <strong>{analytics.pullRequestStats?.merged ?? 0}</strong>
              </article>
              <article className="metric-mini">
                <p>Closed</p>
                <strong>{analytics.pullRequestStats?.closed ?? 0}</strong>
              </article>
              <article className="metric-mini">
                <p>Avg review time</p>
                <strong>{analytics.pullRequestStats?.averageReviewTimeHours ?? 0}h</strong>
              </article>
            </div>
          </section>
        </>
      ) : (
        <div className="panel p-8">{reposQuery.isLoading ? "Loading repositories..." : "Connect GitHub and sync repositories in Settings."}</div>
      )}
    </div>
  );
}

export default AnalyticsPage;
