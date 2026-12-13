# bldrama — BL 숏드라마 생성 파이프라인 (PoC)

로그라인 → 샷리스트 → 컷별 AI 영상 → 자막/BGM 합성 → `final.mp4`

## 빠른 시작 (API 키 없이 전체 흐름 검증)
```bash
python3 run.py plan  demo --logline "재회 로맨스" --seconds 30 --clip 5
python3 run.py prompts demo --style webtoon_soft          # 최종 프롬프트 미리보기(무과금)
python3 run.py render  demo --style webtoon_soft --provider mock
python3 run.py assemble demo --style webtoon_soft         # projects/demo/final.mp4
```
요구사항: Python 3.10+, FFmpeg (외부 패키지 없음)

## 3분 에피소드 (실사용)
```bash
export ANTHROPIC_API_KEY=...   # 샷리스트 자동 생성(없으면 템플릿 → 직접 편집)
export ARK_API_KEY=...         # Seedance(BytePlus ModelArk)
python3 run.py plan ep01 --logline "..." --seconds 180 --clip 5     # 36컷
python3 run.py render ep01 --style webtoon_soft --provider seedance --only 1 2 3   # 먼저 3컷만 테스트
python3 run.py render ep01 --style webtoon_soft --provider seedance               # 이미 만든 컷은 건너뜀
python3 run.py render ep01 --style webtoon_soft --provider seedance --only 7 --force  # 마음에 안 드는 컷만 재생성
python3 run.py assemble ep01 --style webtoon_soft --bgm bgm.mp3
```

## 스타일 바꾸기
`styles/*.yaml` 복사 → `prompt_prefix`, `negative`, `aspect_ratio`, `resolution`, 자막 등 수정.
같은 샷리스트로 `--style`만 바꿔 다시 렌더하면 화풍이 바뀝니다.

## 엔진 추가
`bldrama/providers/`에 `VideoProvider.generate_clip()`만 구현하고 `__init__.py`에 등록.

## 한계 / 확인 필요
- Seedance 엔드포인트·모델 ID·파라미터는 BytePlus 콘솔 최신 문서와 대조 필요(샌드박스에서 실호출 미검증).
- 캐릭터 일관성: `projects/<name>/refs/NNN.png`를 두면 해당 컷은 image-to-video로 생성(첫 프레임 고정).
- 대사 음성(TTS)·립싱크는 미구현(자막만). 다음 단계 과제.
- 실존 인물 닮은 얼굴/목소리, 미성년 외형, 성적 묘사는 쓰지 않는 것을 전제로 설계.
