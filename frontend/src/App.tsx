import { useEffect, useMemo, useState } from 'react';
import './App.css';
import { api } from './api';
import type { DocumentItem } from './types';

const sampleText = `스마트 제조 공정 데이터를 분석해서 이상 징후를 조기에 감지한다.
현장 센서, 설비 로그, 작업 이력 데이터를 함께 활용한다.
관리자는 주제와 개념을 바탕으로 운영 규칙을 빠르게 정리하고 싶어 한다.`;

function App() {
  const [documents, setDocuments] = useState<DocumentItem[]>([]);
  const [selectedId, setSelectedId] = useState<number | null>(null);
  const [title, setTitle] = useState('');
  const [sourceText, setSourceText] = useState(sampleText);
  const [jsonText, setJsonText] = useState('');
  const [message, setMessage] = useState('백엔드 연결 후 JSON을 생성해보세요.');
  const [isLoading, setIsLoading] = useState(false);

  const selectedDocument = useMemo(
    () => documents.find((document) => document.id === selectedId) ?? null,
    [documents, selectedId],
  );

  useEffect(() => {
    void loadDocuments();
  }, []);

  async function loadDocuments() {
    try {
      const result = await api.listDocuments();
      setDocuments(result);
      if (result.length > 0 && selectedId === null) {
        hydrateForm(result[0]);
      }
    } catch (error) {
      setMessage(error instanceof Error ? error.message : '문서 목록을 불러오지 못했습니다.');
    }
  }

  function hydrateForm(document: DocumentItem) {
    setSelectedId(document.id);
    setTitle(document.title);
    setSourceText(document.sourceText);
    setJsonText(JSON.stringify(document.structuredData, null, 2));
  }

  async function handleGenerate() {
    if (!sourceText.trim()) {
      setMessage('원문 텍스트를 먼저 입력해주세요.');
      return;
    }

    setIsLoading(true);
    try {
      const generated = await api.generateJson({ title, sourceText });
      setJsonText(JSON.stringify(generated, null, 2));
      setMessage('구조화된 JSON을 생성했습니다. 필요한 값을 바로 수정할 수 있습니다.');
    } catch (error) {
      setMessage(error instanceof Error ? error.message : 'JSON 생성에 실패했습니다.');
    } finally {
      setIsLoading(false);
    }
  }

  async function handleSave() {
    if (!title.trim()) {
      setMessage('제목을 입력해주세요.');
      return;
    }

    if (!sourceText.trim()) {
      setMessage('원문 텍스트를 입력해주세요.');
      return;
    }

    try {
      JSON.parse(jsonText);
    } catch {
      setMessage('JSON 형식이 올바르지 않습니다.');
      return;
    }

    setIsLoading(true);
    try {
      const payload = {
        title,
        sourceText,
        structuredJson: jsonText,
      };

      const saved = selectedId
        ? await api.updateDocument(selectedId, payload)
        : await api.createDocument(payload);

      setMessage(selectedId ? '문서를 수정했습니다.' : '문서를 저장했습니다.');
      await loadDocuments();
      hydrateForm(saved);
    } catch (error) {
      setMessage(error instanceof Error ? error.message : '저장에 실패했습니다.');
    } finally {
      setIsLoading(false);
    }
  }

  async function handleDelete() {
    if (!selectedId) {
      setMessage('삭제할 문서를 먼저 선택해주세요.');
      return;
    }

    setIsLoading(true);
    try {
      await api.deleteDocument(selectedId);
      setSelectedId(null);
      setTitle('');
      setSourceText(sampleText);
      setJsonText('');
      setMessage('문서를 삭제했습니다.');
      await loadDocuments();
    } catch (error) {
      setMessage(error instanceof Error ? error.message : '삭제에 실패했습니다.');
    } finally {
      setIsLoading(false);
    }
  }

  function handleNewDocument() {
    setSelectedId(null);
    setTitle('');
    setSourceText(sampleText);
    setJsonText('');
    setMessage('새 문서를 작성 중입니다.');
  }

  return (
    <div className="app-shell">
      <aside className="sidebar">
        <div>
          <p className="eyebrow">TIC</p>
          <h1>JSON Structuring Studio</h1>
          <p className="sidebar-copy">
            텍스트를 구조화된 JSON으로 만들고, SUBJECT / CONCEPTS 중심으로 편집한 뒤 PostgreSQL에 저장합니다.
          </p>
        </div>

        <button className="ghost-button" onClick={handleNewDocument} type="button">
          새 문서
        </button>

        <div className="document-list">
          {documents.map((document) => (
            <button
              key={document.id}
              className={`document-card ${document.id === selectedId ? 'active' : ''}`}
              onClick={() => hydrateForm(document)}
              type="button"
            >
              <strong>{document.title}</strong>
              <span>{document.subject}</span>
              <small>{document.concepts.join(', ')}</small>
            </button>
          ))}
          {documents.length === 0 && <p className="empty-state">아직 저장된 문서가 없습니다.</p>}
        </div>
      </aside>

      <main className="workspace">
        <section className="panel">
          <div className="panel-header">
            <div>
              <p className="eyebrow">Input</p>
              <h2>Source Document</h2>
            </div>
            <span className="status-pill">{selectedDocument ? `Editing #${selectedDocument.id}` : 'New Draft'}</span>
          </div>

          <label>
            제목
            <input value={title} onChange={(event) => setTitle(event.target.value)} placeholder="예: 제조 공정 이상 징후 분석" />
          </label>

          <label>
            원문 텍스트
            <textarea
              className="source-area"
              value={sourceText}
              onChange={(event) => setSourceText(event.target.value)}
              placeholder="분석할 텍스트를 입력하세요."
            />
          </label>

          <div className="button-row">
            <button className="primary-button" onClick={handleGenerate} type="button" disabled={isLoading}>
              {isLoading ? '처리 중...' : 'JSON 생성'}
            </button>
            <button className="secondary-button" onClick={handleSave} type="button" disabled={isLoading}>
              저장
            </button>
            <button className="danger-button" onClick={handleDelete} type="button" disabled={isLoading || !selectedId}>
              삭제
            </button>
          </div>
        </section>

        <section className="panel panel-editor">
          <div className="panel-header">
            <div>
              <p className="eyebrow">Editor</p>
              <h2>Structured JSON</h2>
            </div>
          </div>

          <textarea
            className="json-editor"
            value={jsonText}
            onChange={(event) => setJsonText(event.target.value)}
            placeholder={`JSON 생성 버튼을 누르면 SUBJECT, CONCEPTS, SUMMARY 등이 채워집니다.`}
          />

          <div className="message-box">{message}</div>
        </section>
      </main>
    </div>
  );
}

export default App;
