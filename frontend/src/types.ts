export type StructuredData = Record<string, unknown>;

export interface DocumentItem {
  id: number;
  title: string;
  sourceText: string;
  subject: string;
  concepts: string[];
  structuredData: StructuredData;
  createdAt: string;
  updatedAt: string;
}

export interface GenerateRequest {
  title: string;
  sourceText: string;
}

export interface SaveRequest {
  title: string;
  sourceText: string;
  structuredJson: string;
}
