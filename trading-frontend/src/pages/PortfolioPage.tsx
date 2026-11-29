import {type ReactElement, useCallback, useEffect, useState} from "react";
import {NavLink, useLocation} from "react-router";

import {getPortfolio} from "../api/portfolioApi.ts";
import {getOrders} from "../api/orderApi.ts";
import {getIbkrAccountSummary} from "../api/IbkrApi.ts";

import type Portfolio from "../models/Portfolio.ts";
import type Order from "../models/Order.ts";

import OrderList from "../components/elements/lists/OrderList.tsx";
import type IbkrAccountSummary from "../models/IbkrAccountSummary.ts";
import useRefreshTimer from "../hooks/useRefreshTimer.ts";
import useIbkrConnection from "../hooks/useIbkrConnection.ts";

export default function PortfolioPage(): ReactElement {

    const [portfolio, setPortfolio] = useState<Portfolio>();
    const [ibkrAccountSummary, setIbkrAccountSummary] = useState<IbkrAccountSummary>();
    const [orders, setOrders] = useState<Order[]>([]);

    const [orderListNumber, setOrderListNumber] = useState<number>(20);
    const location = useLocation();

    // ============================================================
    // Connection
    // ============================================================

    const { connected, connecting, error} = useIbkrConnection();

    // ============================================================
    // Load Portfolio
    // ============================================================

    useEffect(() => {
        if (!connected) return;

        const load = async () => {
            try {
                const portfolioData = await getPortfolio();
                setPortfolio(portfolioData);

                const orderData = await getOrders();
                setOrders(orderData);

            } catch (error) {
                console.error("Failed to load portfolio:", error);
            }
        };

        void load();

    }, [connected, location.key]);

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

    const formatMoney = (value?: number): string => {
        if (value === undefined || value === null) return "—";

        return new Intl.NumberFormat("en-US", {
            minimumFractionDigits: 2,
            maximumFractionDigits: 2
        }).format(value);
    };

    function getPnLColor(value?: number | null): string {
        if (value == null || value === 0) return "text-gray-400";

        return value > 0
            ? "text-green-400"
            : "text-red-400";
    }

    // ============================================================
    // Connecting
    // ============================================================

    if (connecting) {
        return (
            <div className="min-h-screen bg-gray-800 flex items-center justify-center">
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
            <div className="min-h-screen bg-gray-800 flex items-center justify-center flex-col">
                <p className="text-red-800 text-6xl font-semibold pb-5">
                    {error}
                </p>
                <p className="text-red-400 text-lg">
                    Unable to connect to IBKR.
                </p>
            </div>
        );
    }

    // ============================================================
    // Connected Dashboard
    // ============================================================

    return (
        <div className="min-h-screen bg-gray-800 text-white p-8">
            <div className="max-w-7xl mx-auto space-y-8">
                <div className="flex justify-between items-center">
                    <div>
                        <h1 className="text-3xl font-bold">
                            Portfolio Overview
                        </h1>
                    </div>
                </div>

                {/* PORTFOLIO STATS */}

                <div className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-4 gap-5">
                    <div className="bg-gray-900 border border-gray-800 rounded-xl p-6">
                        <p className="text-gray-400 text-sm">
                            IBKR Net Liquidation
                        </p>
                        <p className="text-3xl font-semibold mt-3 ">
                            ${formatMoney(ibkrAccountSummary?.netLiquidation)}
                        </p>
                    </div>

                    <div className="bg-gray-900 border border-gray-800 rounded-xl p-6">
                        <p className="text-gray-400 text-sm mb-3">
                            IBKR Available Funds
                        </p>

                        <p className="text-2xl font-semibold">
                            ${formatMoney(ibkrAccountSummary?.availableFunds)}
                        </p>
                    </div>

                    {/* IBKR PROFIT & LOSS */}

                    <div className="bg-gray-900 border border-gray-800 rounded-xl p-6">
                        <p className="text-gray-400 text-sm mb-4">
                            IBKR Profit & Loss
                        </p>

                        <div className="flex flex-col gap-3">
                            <div className="flex justify-between items-center">
                                <span className="text-gray-400 text-sm">
                                    Daily P&L
                                </span>

                                <span className={`font-semibold ${getPnLColor(ibkrAccountSummary?.dailyPnL)}`}>
                                    ${formatMoney(ibkrAccountSummary?.dailyPnL)}
                                </span>
                            </div>

                            <div className="flex justify-between items-center">
                                <span className="text-gray-400 text-sm">
                                    Realized P&L
                                </span>

                                <span className={`font-semibold ${getPnLColor(ibkrAccountSummary?.realizedPnL)}`}>
                                    ${formatMoney(ibkrAccountSummary?.realizedPnL)}
                                </span>
                            </div>

                            <div className="flex justify-between items-center">
                                <span className="text-gray-400 text-sm">
                                    Unrealized P&L
                                </span>

                                <span className={`font-semibold ${getPnLColor(ibkrAccountSummary?.unrealizedPnL)}`}>
                                     ${formatMoney(ibkrAccountSummary?.unrealizedPnL)}
                                </span>
                            </div>
                        </div>
                    </div>

                    {/* ACTIVE TRADERS */}

                    <NavLink
                        to="/portfolio/traders/"
                        className="
                            bg-gray-900
                            border border-gray-800
                            hover:border-green-500
                            rounded-xl p-6
                            transition-all duration-200
                            hover:-translate-y-1
                        "
                    >

                        <p className="text-gray-400 text-sm">
                            Active Traders
                        </p>

                        <p className="text-3xl font-semibold mt-3">
                            {portfolio?.traders.length ?? 0}
                        </p>
                    </NavLink>

                </div>

                {/* ORDERS */}

                <div className="bg-gray-900 border border-gray-800 rounded-xl overflow-hidden">
                    <div className="flex justify-between items-center p-6 border-b border-gray-800">
                        <div>
                            <h2 className="text-xl font-semibold">
                                Recent Orders
                            </h2>
                        </div>

                        <div className="flex items-center gap-3">
                            <label className="text-sm text-gray-400">
                                Show
                            </label>

                            <select
                                value={orderListNumber}
                                onChange={(e) =>
                                    setOrderListNumber(Number(e.target.value))
                                }
                                className="
                                    bg-gray-800
                                    border border-gray-700
                                    rounded-lg
                                    px-3 py-2
                                    text-sm
                                    outline-none
                                "
                            >
                                <option value={10}>10</option>
                                <option value={20}>20</option>
                                <option value={50}>50</option>
                                <option value={100}>100</option>
                            </select>
                        </div>
                    </div>

                    <div className="p-5">
                        <OrderList
                            orders={orders}
                            nElement={orderListNumber}
                        />
                    </div>
                </div>
            </div>
        </div>
    );
}