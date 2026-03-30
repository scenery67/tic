import type { DocumentItem, GenerateRequest, SaveRequest, StructuredData } from './types';

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL ?? 'http://localhost:8080/api';

async function request<T>(path: string, init?: RequestInit): Promise<T> {
  const response = await fetch(`${API_BASE_URL}${path}`, {
    headers: {
      'Content-Type': 'application/json',
      ...(init?.headers ?? {}),
    },
    ...init,
  });

  if (!response.ok) {
    const message = await response.text();
    throw new Error(message || 'API request failed');
  }

  if (response.status === 204) {
    return undefined as T;
  }

  return response.json() as Promise<T>;
}

export const api = {
  listDocuments: () => request<DocumentItem[]>('/documents'),
  getDocument: (id: number) => request<DocumentItem>(`/documents/${id}`),
  generateJson: (payload: GenerateRequest) =>
    request<StructuredData>('/documents/generate', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),
  createDocument: (payload: SaveRequest) =>
    request<DocumentItem>('/documents', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),
  updateDocument: (id: number, payload: SaveRequest) =>
    request<DocumentItem>(`/documents/${id}`, {
      method: 'PUT',
      body: JSON.stringify(payload),
    }),
  deleteDocument: (id: number) =>
    request<void>(`/documents/${id}`, {
      method: 'DELETE',
    }),
};
