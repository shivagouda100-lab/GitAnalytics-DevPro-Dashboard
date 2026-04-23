import { useEffect, useRef, useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import {
  Area,
  AreaChart,
  Bar,
  BarChart,
  CartesianGrid,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from "recharts";

import { fetchDashboard } from "@/api/dashboard.api";
import { triggerRepositorySync } from "@/api/settings.api";
import { useAuth } from "@/context/AuthContext";

const metricCards = [
  { key: "totalCommitsThisMonth", label: "Total commits this month" },
  { key: "pullRequestsOpen", label: "Pull requests open" },
  { key: "pullRequestsClosed", label: "Pull requests closed" },
  { key: "issuesResolvedThisMonth", label: "Issues resolved this month" },
  { key: "velocityCommitsPerWeek", label: "Velocity (commits/week)" },
];

function DashboardPage() {
  const { user } = useAuth();
  const queryClient = useQueryClient();
  const autoSynced = useRef(false);
  const [syncMessage, setSyncMessage] = useState("");

  const { data, isLoading } = useQuery({
    queryKey: ["dashboard"],
    queryFn: fetchDashboard,
  });

  const syncMutation = useMutation({
    mutationFn: triggerRepositorySync,
    onSuccess: (result) => {
      setSyncMessage(
        `Synced ${result.repositoriesSynced} repos, ${result.commitsSynced} commits, ${result.pullRequestsSynced} PRs, ${result.issuesSynced} issues.`,
      );
      queryClient.invalidateQueries({ queryKey: ["dashboard"] });
      queryClient.invalidateQueries({ queryKey: ["analytics-repositories"] });
      queryClient.invalidateQueries({ queryKey: ["synced-repositories"] });
    },
  });

  useEffect(() => {
    if (!user?.githubConnected || autoSynced.current) {
      return;
    }
    autoSynced.current = true;
    syncMutation.mutate();
  }, [syncMutation, user?.githubConnected]);

  return (
    <div className="space-y-6 animate-enter">
      <section className="hero-panel">
        <p className="eyebrow">Developer Productivity Dashboard</p>
        <h2 className="text-2xl md:text-3xl font-semibold">Team performance and engineering velocity in one view</h2>
        <p className="text-sm text-[var(--text-muted)] mt-2">
          Auto-sync is {user?.githubConnected ? "enabled" : "disabled"}. Add your GitHub token in Settings to unlock live analytics.
        </p>
        {syncMessage && <p className="mt-3 text-sm text-emerald-300">{syncMessage}</p>}
      </section>

      {isLoading ? (
        <div className="panel p-8">Loading dashboard...</div>
      ) : (
        <>
          <section className="grid gap-4 md:grid-cols-2 xl:grid-cols-5">
            {metricCards.map((card) => (
              <article key={card.key} className="panel p-4">
                <p className="text-xs uppercase tracking-wide text-[var(--text-muted)]">{card.label}</p>
                <p className="mt-2 text-2xl font-semibold">{data?.kpis?.[card.key] ?? 0}</p>
              </article>
            ))}
          </section>

          <section className="grid gap-4 xl:grid-cols-2">
            <article className="panel p-4 md:p-6">
              <h3 className="text-lg font-medium">Activity over time</h3>
              <p className="text-sm text-[var(--text-muted)] mb-4">Daily commit signal across the last 30 days</p>
              <div className="h-72">
                <ResponsiveContainer width="100%" height="100%">
                  <AreaChart data={data?.activityOverTime || []}>
                    <defs>
                      <linearGradient id="activityGradient" x1="0" y1="0" x2="0" y2="1">
                        <stop offset="5%" stopColor="#f2a900" stopOpacity={0.8} />
                        <stop offset="95%" stopColor="#f2a900" stopOpacity={0.02} />
                      </linearGradient>
                    </defs>
                    <CartesianGrid strokeDasharray="4 4" stroke="rgba(255,255,255,0.1)" />
                    <XAxis dataKey="label" tick={{ fill: "#b8b5ad", fontSize: 11 }} />
                    <YAxis tick={{ fill: "#b8b5ad", fontSize: 11 }} />
                    <Tooltip />
                    <Area type="monotone" dataKey="value" stroke="#f2a900" fill="url(#activityGradient)" strokeWidth={2} />
                  </AreaChart>
                </ResponsiveContainer>
              </div>
            </article>

            <article className="panel p-4 md:p-6">
              <h3 className="text-lg font-medium">Weekly statistics</h3>
              <p className="text-sm text-[var(--text-muted)] mb-4">Commits, pull requests, and issues resolved per week</p>
              <div className="h-72">
                <ResponsiveContainer width="100%" height="100%">
                  <BarChart data={data?.weeklyStatistics || []}>
                    <CartesianGrid strokeDasharray="4 4" stroke="rgba(255,255,255,0.1)" />
                    <XAxis dataKey="week" tick={{ fill: "#b8b5ad", fontSize: 11 }} />
                    <YAxis tick={{ fill: "#b8b5ad", fontSize: 11 }} />
                    <Tooltip />
                    <Bar dataKey="commits" fill="#f2a900" radius={[4, 4, 0, 0]} />
                    <Bar dataKey="pullRequests" fill="#2dd4bf" radius={[4, 4, 0, 0]} />
                    <Bar dataKey="issuesResolved" fill="#60a5fa" radius={[4, 4, 0, 0]} />
                  </BarChart>
                </ResponsiveContainer>
              </div>
            </article>
          </section>

          <section className="panel p-4 md:p-6">
            <h3 className="text-lg font-medium">Recent activity (latest 15)</h3>
            <p className="text-sm text-[var(--text-muted)] mb-4">Latest delivery events across commits, pull requests, and issues</p>
            <div className="overflow-x-auto">
              <table className="w-full text-sm">
                <thead>
                  <tr className="text-left text-[var(--text-muted)]">
                    <th className="py-2">Type</th>
                    <th className="py-2">Title</th>
                    <th className="py-2">Repository</th>
                    <th className="py-2">Actor</th>
                    <th className="py-2">Status</th>
                    <th className="py-2">Time</th>
                  </tr>
                </thead>
                <tbody>
                  {(data?.recentActivity || []).map((item, index) => (
                    <tr key={`${item.type}-${index}`} className="border-t border-[var(--line)]">
                      <td className="py-2">{item.type}</td>
                      <td className="py-2 max-w-[300px] truncate">
                        <a href={item.url} target="_blank" rel="noreferrer" className="hover:text-[var(--accent-main)]">
                          {item.title}
                        </a>
                      </td>
                      <td className="py-2">{item.repository}</td>
                      <td className="py-2">{item.actor}</td>
                      <td className="py-2">{item.status}</td>
                      <td className="py-2">{new Date(item.timestamp).toLocaleString()}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </section>
        </>
      )}
    </div>
  );
}

export default DashboardPage;
