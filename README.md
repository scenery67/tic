# TIC Workspace

`tic`는 Spring Boot + React(TypeScript) + PostgreSQL 기반 JSON 구조화/편집 프로젝트입니다.

## 구성
- `backend`: Gradle 기반 Spring Boot API
- `frontend`: Vite 기반 React TypeScript UI
- `database/create-db.sql`: PostgreSQL 데이터베이스 생성 예시

## 핵심 흐름
1. 원문 텍스트 입력
2. SUBJECT / CONCEPTS / SUMMARY 등을 포함한 JSON 생성
3. 웹 UI에서 JSON 직접 수정
4. PostgreSQL에 저장 및 재조회
