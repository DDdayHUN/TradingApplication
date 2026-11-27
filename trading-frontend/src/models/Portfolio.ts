import type {Trader} from "./Trader.ts";

export default interface Portfolio {
    id: string;
    ibkrAvailableFunds: number;
    ibkrNetLiquidation: number;
    availableCapital: number;
    netLiquidation: number;
    dailyPnL: number;
    realizedPnL: number;
    unrealizedPnL: number;
    traders: Trader[];
}