import type { Trader } from "../models/Trader.ts";

export function calculateTotalReturn(
    traders: Trader[],
    unrealizedPnl: number
): number {
    const totalCapital = calculatePortfolioCapital(traders);

    if (totalCapital <= 0) return 0;

    return (unrealizedPnl / totalCapital) * 100;
}

export function calculatePortfolioCapital(traders: Trader[]): number {
    return calculateAvailableCapital(traders)
        + calculateInvestedCapital(traders);
}

export function calculateInvestedCapital(traders: Trader[]): number {
    return traders.reduce((total, trader) => {
        return total + trader.holdings.reduce(
            (sum, holding) => sum + holding.amount * holding.entryPrice,
            0
        );
    }, 0);
}

export function calculateAvailableCapital(traders: Trader[]): number {
    return traders.reduce(
        (total, trader) => total + trader.availableCapital,
        0
    );
}

export function calculatePortfolioValue(
    traders: Trader[],
    unrealizedPnl: number
): number {
    return calculatePortfolioCapital(traders) + unrealizedPnl;
}