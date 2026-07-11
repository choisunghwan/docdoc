package kr.ddokddok.llm;

/**
 * 비서(에이전트) 응답 생성에 쓰이는 LLM 어댑터. 구현체는 설정(llm.provider)에 따라
 * 로컬(Ollama, 기본) 또는 외부(Claude, 개발용) 중 하나만 활성화된다.
 */
public interface LlmClient {

    /**
     * 시스템 프롬프트(페르소나)와 사용자 질문을 넣어 답변을 생성한다.
     */
    String ask(String systemPrompt, String userPrompt);

    /**
     * 산출물 원문을 근거만으로 요약한다.
     */
    String summarize(String documentText);
}
