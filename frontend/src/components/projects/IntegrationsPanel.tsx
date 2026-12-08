import { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { integrationsApi } from '../../api/integrations';
import Button from '../common/Button';
import ErrorAlert from '../common/ErrorAlert';
import Spinner from '../common/Spinner';
import { GIT_PROVIDERS, type GitProvider, type Integration, type IntegrationInput } from '../../types';
import { parseError } from '../../utils/errors';

const LABELS: Record<GitProvider, string> = {
  GITHUB: 'GitHub',
  GITLAB: 'GitLab',
  GITEA: 'Gitea',
  BITBUCKET: 'Bitbucket Cloud',
};

const DEFAULTS: IntegrationInput = { enabled: true, taskKeyPrefix: 'PF', onOpen: true, onMerge: true, onClose: true };

type FlagKey = 'enabled' | 'onOpen' | 'onMerge' | 'onClose';

function ProviderCard({ projectId, provider, existing }: { projectId: number; provider: GitProvider; existing?: Integration }) {
  const qc = useQueryClient();
  const [form, setForm] = useState<IntegrationInput>(existing ?? DEFAULTS);
  const [secret, setSecret] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  const done = (data?: Integration) => {
    setError(null);
    if (data?.secret) setSecret(data.secret);
    qc.invalidateQueries({ queryKey: ['integrations', projectId] });
  };
  const fail = (e: unknown) => setError(parseError(e).message);

  const save = useMutation({ mutationFn: () => integrationsApi.save(projectId, provider, form), onSuccess: done, onError: fail });
  const rotate = useMutation({ mutationFn: () => integrationsApi.rotateSecret(projectId, provider), onSuccess: done, onError: fail });
  const remove = useMutation({
    mutationFn: () => integrationsApi.remove(projectId, provider),
    onSuccess: () => {
      setSecret(null);
      done();
    },
    onError: fail,
  });

  const toggle = (key: FlagKey, label: string) => (
    <label className="flex items-center gap-2 text-sm">
      <input type="checkbox" checked={form[key]} onChange={(e) => setForm({ ...form, [key]: e.target.checked })} />
      {label}
    </label>
  );

  const webhookUrl = existing ? `${window.location.origin}${existing.webhookPath}` : null;

  return (
    <div className="space-y-3 rounded-md border border-slate-200 p-3">
      <h3 className="font-medium text-slate-900">{LABELS[provider]}</h3>
      <ErrorAlert message={error} />
      <div className="grid gap-2 sm:grid-cols-2">
        {toggle('enabled', 'Enabled')}
        <label className="flex items-center gap-2 text-sm">
          Task key prefix
          <input
            aria-label={`${LABELS[provider]} task key prefix`}
            value={form.taskKeyPrefix}
            maxLength={20}
            onChange={(e) => setForm({ ...form, taskKeyPrefix: e.target.value })}
            className="w-24 rounded border border-slate-300 px-2 py-1"
          />
        </label>
        {toggle('onOpen', 'Opened → In review')}
        {toggle('onMerge', 'Merged → Done')}
        {toggle('onClose', 'Closed → In progress')}
      </div>
      {webhookUrl && (
        <p className="break-all text-xs text-slate-600">
          Webhook URL: <code>{webhookUrl}</code>
        </p>
      )}
      {secret && (
        <p role="status" className="break-all rounded bg-amber-50 p-2 text-xs text-amber-900">
          Secret (shown only once, copy it now): <code>{secret}</code>
        </p>
      )}
      <div className="flex flex-wrap gap-2">
        <Button onClick={() => save.mutate()} loading={save.isPending}>
          {existing ? 'Save' : 'Enable'}
        </Button>
        {existing && (
          <>
            <Button variant="secondary" onClick={() => rotate.mutate()} loading={rotate.isPending}>
              Rotate secret
            </Button>
            <Button variant="danger" onClick={() => remove.mutate()} loading={remove.isPending}>
              Remove
            </Button>
          </>
        )}
      </div>
    </div>
  );
}

export default function IntegrationsPanel({ projectId }: { projectId: number }) {
  const list = useQuery({ queryKey: ['integrations', projectId], queryFn: () => integrationsApi.list(projectId) });
  return (
    <section className="rounded-lg border border-slate-200 bg-white p-4 shadow-sm" aria-labelledby="integrations-heading">
      <h2 id="integrations-heading" className="mb-1 text-sm font-semibold text-slate-700">
        Pull request automation
      </h2>
      <p className="mb-3 text-xs text-slate-500">
        Mention a task as <code>PF-&lt;task id&gt;</code> in a pull request title, branch or description to link and update it.
      </p>
      {list.isLoading && <Spinner />}
      <ErrorAlert message={list.error ? parseError(list.error).message : null} />
      {list.data && (
        <div className="grid gap-3 md:grid-cols-2">
          {GIT_PROVIDERS.map((provider) => (
            <ProviderCard
              key={provider}
              projectId={projectId}
              provider={provider}
              existing={list.data.find((i) => i.provider === provider)}
            />
          ))}
        </div>
      )}
    </section>
  );
}
