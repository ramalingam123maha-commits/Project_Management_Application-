import { useQuery } from '@tanstack/react-query';
import { integrationsApi } from '../../api/integrations';

const badge = {
  OPEN: 'bg-green-100 text-green-800',
  MERGED: 'bg-purple-100 text-purple-800',
  CLOSED: 'bg-slate-200 text-slate-700',
} as const;

export default function PullRequestList({ taskId }: { taskId: number }) {
  const prs = useQuery({ queryKey: ['pull-requests', taskId], queryFn: () => integrationsApi.pullRequests(taskId) });
  if (!prs.data || prs.data.length === 0) return null;
  return (
    <section aria-labelledby="prs-heading" className="rounded-lg border border-slate-200 bg-white p-4 shadow-sm">
      <h2 id="prs-heading" className="mb-3 text-sm font-semibold text-slate-700">
        Pull requests
      </h2>
      <ul className="space-y-2 text-sm">
        {prs.data.map((pr) => (
          <li key={`${pr.provider}-${pr.repo}-${pr.number}`} className="flex items-center gap-2">
            <span className={`rounded px-2 py-0.5 text-xs font-medium ${badge[pr.state]}`}>{pr.state}</span>
            {/* Only http(s) URLs become links, so a crafted payload cannot inject a javascript: URL. */}
            {/^https?:\/\//.test(pr.url) ? (
              <a href={pr.url} target="_blank" rel="noopener noreferrer" className="break-words text-indigo-600 hover:underline">
                {pr.repo} #{pr.number}: {pr.title}
              </a>
            ) : (
              <span className="break-words">
                {pr.repo} #{pr.number}: {pr.title}
              </span>
            )}
          </li>
        ))}
      </ul>
    </section>
  );
}
