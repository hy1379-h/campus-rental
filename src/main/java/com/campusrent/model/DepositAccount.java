package com.campusrent.model;

import com.campusrent.util.Dicts;

public class DepositAccount {

    private final long userId;
    private final int availableCents;
    private final int frozenCents;
    private final int creditUsedCents;
    private final int totalInCents;
    private final int totalOutCents;

    public DepositAccount(long userId, int availableCents, int frozenCents, int creditUsedCents,
                          int totalInCents, int totalOutCents) {
        this.userId = userId;
        this.availableCents = availableCents;
        this.frozenCents = frozenCents;
        this.creditUsedCents = creditUsedCents;
        this.totalInCents = totalInCents;
        this.totalOutCents = totalOutCents;
    }

    public long getUserId() { return userId; }
    public int getAvailableCents() { return availableCents; }
    public int getFrozenCents() { return frozenCents; }
    public int getCreditUsedCents() { return creditUsedCents; }
    public int getTotalInCents() { return totalInCents; }
    public int getTotalOutCents() { return totalOutCents; }

    public String getAvailableText() { return Dicts.yuan(availableCents); }
    public String getFrozenText() { return Dicts.yuan(frozenCents); }
    public String getCreditUsedText() { return Dicts.yuan(creditUsedCents); }
    public String getBalanceText() { return Dicts.yuan(availableCents + frozenCents); }
    public String getTotalInText() { return Dicts.yuan(totalInCents); }
    public String getTotalOutText() { return Dicts.yuan(totalOutCents); }

    public boolean isLocked() { return frozenCents > 0; }
}
