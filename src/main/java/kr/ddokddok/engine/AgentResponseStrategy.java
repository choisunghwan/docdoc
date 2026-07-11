package kr.ddokddok.engine;

import kr.ddokddok.org.Agent;
import kr.ddokddok.org.Team;

/**
 * 비서의 dataSourceStrategy에 따라 답변을 만드는 전략. 새 전략을 추가하려면
 * 이 인터페이스를 구현한 빈을 추가하기만 하면 되고, AgentExecutionService는 수정할 필요가 없다.
 */
public interface AgentResponseStrategy {

    Agent.DataSourceStrategy supports();

    AgentAnswer answer(Agent agent, Team team, String question);
}
