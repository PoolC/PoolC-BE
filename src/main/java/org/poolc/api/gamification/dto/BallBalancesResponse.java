package org.poolc.api.gamification.dto;

import lombok.Getter;
@Getter
public class BallBalancesResponse {
    private final long normal;
    private final long master;
    private final Long cardPackBalance;
    private final String rewardType;

    public BallBalancesResponse(long normal, long master) {
        this(normal, master, null, "BALL");
    }

    public BallBalancesResponse(long normal, long master, Long cardPackBalance, String rewardType) {
        this.normal = normal;
        this.master = master;
        this.cardPackBalance = cardPackBalance;
        this.rewardType = rewardType;
    }
}
