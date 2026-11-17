import { type ReactElement, useEffect, useState } from "react";
import {NavLink, useLocation} from "react-router";

import { getPortfolio } from "../api/portfolioApi.ts";
import { getOrders } from "../api/orderApi.ts";
import { connect, disconnect, isIbkrConnected } from "../api/IbkrApi.ts";

import type Portfolio from "../models/Portfolio.ts";
import type Order from "../models/Order.ts";

import OrderList from "../components/elements/lists/OrderList.tsx";

export default function PortfolioPage(): ReactElement {

    const [portfolio, setPortfolio] = useState<Portfolio>();
    const [orders, setOrders] = useState<Order[]>([]);
    const [connected, setConnected] = useState<boolean>(false);

    const [orderListNumber, setOrderListNumber] = useState<number>(20);
    const location = useLocation();

    const [loading, setLoading] = useState<boolean>(true);
    const [connecting, setConnecting] = useState<boolean>(false);

    // ============================================================
    // Connection
    // ============================================================

    const handleConnect = async () => {
        setConnecting(true);
        try {
            const result = await connect({ port: 4002 });
            setConnected(result);
        } catch (error) {
            console.error("IBKR connection failed:", error);
        } finally {
            setConnecting(false);
        }
    };

    const handleDisconnect = async () => {
        try {
            await disconnect();
            setConnected(false);
            setPortfolio(undefined);
            setOrders([]);
        } catch (error) {
            console.error("IBKR disconnection failed:", error);
        }
    };

    // ============================================================
    // Load Portfolio
    // ============================================================

    useEffect(() => {

        const load = async () => {
            try {
                const isConnected = await isIbkrConnected();

                setConnected(isConnected);

                if (!isConnected) return;

                const portfolioData = await getPortfolio();
                setPortfolio(portfolioData);

                if (portfolioData) {
                    const orderData = await getOrders();
                    setOrders(orderData);
                }

            } catch (error) {
                console.error(error);
            } finally {
                setLoading(false);
            }
        };

        load();

    }, [connected, location.key]);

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

    // ============================================================
    // Loading
    // ============================================================

    if (loading) {
        return (
            <div className="min-h-screen bg-gray-800 flex items-center justify-center">
                <p className="text-gray-400 text-lg">
                    Loading portfolio...
                </p>
            </div>
        );
    }

    // ============================================================
    // Disconnected
    // ============================================================

    if (!connected) {
        return (
            <div
                className="
                min-h-screen
                flex flex-col items-center justify-center
                bg-cover bg-center bg-no-repeat
                relative
            "
                style={{
                    backgroundImage: "url('/public/wallpaper.png')"
                }}
            >
                {/* Connect button */}
                <button
                    type="button"
                    onClick={handleConnect}
                    disabled={connecting}
                    className="
                    text-red-500
                    text-7xl
                    font-semibold
                    disabled:opacity-50
                    cursor-pointer
                    bg-red-900
                    rounded-2xl
                    animate-bounce
                    hover:animate-spin
                    p-3
                "
                >
                    IBKR
                </button>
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
                            ${formatMoney(portfolio?.ibkrNetLiquidation)}
                        </p>
                    </div>

                    <div className="bg-gray-900 border border-gray-800 rounded-xl p-6">
                        <p className="text-gray-400 text-sm mb-3">
                            IBKR Available Funds
                        </p>

                        <p className="text-2xl font-semibold">
                            ${formatMoney(portfolio?.ibkrAvailableFunds)}
                        </p>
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

                    <div className="flex flex-col items-center gap-5 bg-gray-900 border border-gray-800 rounded-xl p-6">
                        <div className="flex items-center gap-2 text-green-400">
                            <div className="w-2.5 h-2.5 bg-green-400 rounded-full" />
                            <span className="text-sm font-medium">
                                IBKR
                            </span>
                        </div>
                        <button
                            type="button"
                            onClick={handleDisconnect}
                            className="
                                px-4 py-2
                                bg-gray-800
                                hover:bg-red-600
                                border border-gray-700
                                rounded-lg
                                text-sm
                                transition-colors duration-200
                                cursor-pointer
                            "
                        >
                            Disconnect
                        </button>
                    </div>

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