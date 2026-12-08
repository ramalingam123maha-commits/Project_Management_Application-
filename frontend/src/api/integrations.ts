import { api } from './client';
import type { GitProvider, Integration, IntegrationInput, PullRequestLink } from '../types';

const path = (projectId: number, provider: GitProvider) =>
  `/projects/${projectId}/integrations/${provider.toLowerCase()}`;

export const integrationsApi = {
  list: (projectId: number) => api.get<Integration[]>(`/projects/${projectId}/integrations`).then((r) => r.data),
  save: (projectId: number, provider: GitProvider, data: IntegrationInput) =>
    api.put<Integration>(path(projectId, provider), data).then((r) => r.data),
  rotateSecret: (projectId: number, provider: GitProvider) =>
    api.post<Integration>(`${path(projectId, provider)}/rotate-secret`).then((r) => r.data),
  remove: (projectId: number, provider: GitProvider) => api.delete(path(projectId, provider)).then(() => undefined),
  pullRequests: (taskId: number) =>
    api.get<PullRequestLink[]>(`/tasks/${taskId}/pull-requests`).then((r) => r.data),
};
