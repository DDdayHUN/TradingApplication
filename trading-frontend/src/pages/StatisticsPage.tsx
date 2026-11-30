import type IbkrAccountSummary from "../models/IbkrAccountSummary.ts";
import {type ReactElement, useCallback, useState} from "react";
import {getIbkrAccountSummary} from "../api/IbkrApi.ts";
import useRefreshTimer from "../hooks/useRefreshTimer.ts";
import DashboardCard from "../components/elements/card/DashboardCard.tsx";
import Header from "../components/elements/basic/header/Header.tsx";
import {calculateTotalReturn} from "../utils/Math.ts";
import useCurrentPortfolio from "../hooks/useCurrentPortfolio.ts";

export default function StatisticsPage(): ReactElement {

    // ============================================================
    // Field(s)
    // ============================================================
    const { portfolio } = useCurrentPortfolio();
    const [ibkrAccountSummary, setIbkrAccountSummary] = useState<IbkrAccountSummary>();
    const totalReturn = calculateTotalReturn(
        portfolio?.traders ?? [],
        ibkrAccountSummary?.unrealizedPnL ?? 0
    );

    // ============================================================
    // Load Statistics
    // ============================================================

    const refreshAccountSummary = useCallback(async () => {
        setIbkrAccountSummary(await getIbkrAccountSummary());
    }, []);

    useRefreshTimer(refreshAccountSummary, 2000, true);

    // ============================================================
    // Helpers
    // ============================================================

    const formatMoney = (value?: number | null): string => {
        if (value == null) return "—";

        return new Intl.NumberFormat("en-US", {
            style: "currency",
            currency: "USD",
            minimumFractionDigits: 2,
            maximumFractionDigits: 2
        }).format(value);
    };

    const getPnLColor = (value?: number | null): string => {
        if (value == null || value === 0) return "text-gray-400";

        return value > 0
            ? "text-positive"
            : "text-negative";
    };

    // ============================================================
    // Statistics Dashboard
    // ============================================================

    return (
        <>
            <section className="space-y-4">

                <Header title = "Account Overview" className = "w-full" />

                <div className="grid grid-cols-1 md:grid-cols-2 gap-5">

                    <DashboardCard title="Net Liquidation"
                                   value={formatMoney(ibkrAccountSummary?.netLiquidation)}
                                   description="Total account value"
                    />

                    <DashboardCard title = "Available Funds"
                                   value = {formatMoney(ibkrAccountSummary?.availableFunds)}
                                    description = "Funds available for trading"
                    />

                </div>
            </section>

            {/* PROFIT & LOSS */}

            <section className="space-y-4">
                <h2 className="text-xl font-semibold">
                    Profit & Loss
                </h2>

                <div className="grid grid-cols-1 md:grid-cols-3 gap-5">
                    <DashboardCard title = "Daily P&L"
                                   value = {formatMoney(ibkrAccountSummary?.dailyPnL)}
                                   valueClassName = {`${getPnLColor(ibkrAccountSummary?.dailyPnL)}`}
                    />

                    <DashboardCard title = "Unrealized P&L"
                                   value = {formatMoney(ibkrAccountSummary?.unrealizedPnL)}
                                   valueClassName = {`${getPnLColor(ibkrAccountSummary?.unrealizedPnL)}`}
                    />

                    <DashboardCard title = "Realized P&L"
                                   value = {formatMoney(ibkrAccountSummary?.realizedPnL)}
                                   valueClassName={`${getPnLColor(ibkrAccountSummary?.realizedPnL)}`}
                    />
                    
                    <DashboardCard title = "Portfolio Return"
                                   value = {`${totalReturn.toFixed(2)}%`}
                                   valueClassName = {`${getPnLColor(totalReturn)}`}
                    />

                </div>
            </section>
        </>
    );
}