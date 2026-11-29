import useIbkrConnection from "../hooks/useIbkrConnection.ts";
import type IbkrAccountSummary from "../models/IbkrAccountSummary.ts";
import { useCallback, useState, type ReactElement } from "react";
import { getIbkrAccountSummary } from "../api/IbkrApi.ts";
import useRefreshTimer from "../hooks/useRefreshTimer.ts";
import IbkrRefreshAnimation from "../components/animations/IbkrRefreshAnimation.tsx";

export default function StatisticsPage(): ReactElement {

    // ============================================================
    // Field(s)
    // ============================================================

    const { connected, connecting, error } = useIbkrConnection();
    const [ibkrAccountSummary, setIbkrAccountSummary] =
        useState<IbkrAccountSummary>();

    // ============================================================
    // Load Statistics
    // ============================================================

    const refreshAccountSummary = useCallback(async () => {
        setIbkrAccountSummary(await getIbkrAccountSummary());
    }, []);

    useRefreshTimer(refreshAccountSummary, 2000, connected);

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
            ? "text-green-400"
            : "text-red-400";
    };

    // ============================================================
    // Connecting
    // ============================================================

    if (connecting) {
        return (
            <div className="min-h-[70vh] flex items-center justify-center">
                <p className="text-gray-400 text-lg animate-pulse">
                    Connecting to IBKR...
                </p>
            </div>
        );
    }

    // ============================================================
    // Disconnected
    // ============================================================

    if (!connected) {
        return (
            <div className="min-h-[70vh] flex flex-col items-center justify-center">
                <p className="text-red-400 text-xl font-semibold">
                    Unable to connect to IBKR.
                </p>

                {error && (
                    <p className="text-gray-400 mt-2">
                        {error}
                    </p>
                )}
            </div>
        );
    }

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

                    <IbkrRefreshAnimation />
                </div>


                <div className="grid grid-cols-1 md:grid-cols-2 gap-5">

                    <div className="bg-gray-900 border border-gray-800 rounded-xl p-6">
                        <p className="text-gray-400 text-sm">
                            Net Liquidation
                        </p>

                        <p className="text-3xl font-semibold mt-3">
                            {formatMoney(ibkrAccountSummary?.netLiquidation)}
                        </p>

                        <p className="text-xs text-gray-500 mt-3">
                            Total account value
                        </p>
                    </div>

                    <div className="bg-gray-900 border border-gray-800 rounded-xl p-6">
                        <p className="text-gray-400 text-sm">
                            Available Funds
                        </p>

                        <p className="text-3xl font-semibold mt-3">
                            {formatMoney(ibkrAccountSummary?.availableFunds)}
                        </p>

                        <p className="text-xs text-gray-500 mt-3">
                            Funds available for trading
                        </p>
                    </div>

                </div>
            </section>

            {/* PROFIT & LOSS */}

            <section className="space-y-4">
                <h2 className="text-xl font-semibold">
                    Profit & Loss
                </h2>

                <div className="grid grid-cols-1 md:grid-cols-3 gap-5">

                    {/* DAILY PNL */}

                    <div className="bg-gray-900 border border-gray-800 rounded-xl p-6">
                        <p className="text-gray-400 text-sm">
                            Daily P&L
                        </p>

                        <p className={`
                            text-3xl font-semibold mt-3
                            ${getPnLColor(ibkrAccountSummary?.dailyPnL)}
                        `}>
                            {formatMoney(ibkrAccountSummary?.dailyPnL)}
                        </p>

                        <p className="text-xs text-gray-500 mt-3">
                            Current daily performance
                        </p>
                    </div>

                    {/* UNREALIZED PNL */}

                    <div className="bg-gray-900 border border-gray-800 rounded-xl p-6">
                        <p className="text-gray-400 text-sm">
                            Unrealized P&L
                        </p>

                        <p className={`
                            text-3xl font-semibold mt-3
                            ${getPnLColor(ibkrAccountSummary?.unrealizedPnL)}
                        `}>
                            {formatMoney(ibkrAccountSummary?.unrealizedPnL)}
                        </p>

                        <p className="text-xs text-gray-500 mt-3">
                            Profit and loss from open positions
                        </p>
                    </div>

                    {/* REALIZED PNL */}

                    <div className="bg-gray-900 border border-gray-800 rounded-xl p-6">
                        <p className="text-gray-400 text-sm">
                            Realized P&L
                        </p>

                        <p className={`
                            text-3xl font-semibold mt-3
                            ${getPnLColor(ibkrAccountSummary?.realizedPnL)}
                        `}>
                            {formatMoney(ibkrAccountSummary?.realizedPnL)}
                        </p>

                        <p className="text-xs text-gray-500 mt-3">
                            Profit and loss from closed positions
                        </p>
                    </div>

                </div>
            </section>
        </>
    );
}