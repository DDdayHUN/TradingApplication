import type IbkrAccountSummary from "../models/IbkrAccountSummary.ts";
import {type ReactElement, useCallback, useState} from "react";
import {getIbkrAccountSummary} from "../api/IbkrApi.ts";
import useRefreshTimer from "../hooks/useRefreshTimer.ts";
import DashboardCard from "../components/elements/card/DashboardCard.tsx";

export default function StatisticsPage(): ReactElement {

    // ============================================================
    // Field(s)
    // ============================================================

    const [ibkrAccountSummary, setIbkrAccountSummary] = useState<IbkrAccountSummary>();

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
            {/* ACCOUNT OVERVIEW */}

            <section className="space-y-4">
                <div className="flex flex-row justify-between items-center w-full">
                    <h2 className="text-3xl font-semibold pl-2">
                        Account Overview
                    </h2>
                </div>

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
                                   description =  "Current daily performance"
                    />

                    <DashboardCard title = "Unrealized P&L"
                                   value = {formatMoney(ibkrAccountSummary?.unrealizedPnL)}
                                   valueClassName = {`${getPnLColor(ibkrAccountSummary?.unrealizedPnL)}`}
                                   description = "Profit and loss from open positions"
                    />

                    <DashboardCard title = "Realized P&L"
                                   value = {formatMoney(ibkrAccountSummary?.realizedPnL)}
                                   valueClassName={`${getPnLColor(ibkrAccountSummary?.realizedPnL)}`}
                                   description = "Profit and loss from closed positions"
                    />

                </div>
            </section>
        </>
    );
}