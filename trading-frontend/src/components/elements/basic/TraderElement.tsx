import type { ReactElement } from "react";
import type { Trader } from "../../../models/Trader.ts";
import DashboardCard from "../card/DashboardCard.tsx";

interface TraderElementProps {
    item: Trader;
}

export default function TraderElement({ item }: TraderElementProps): ReactElement {

    const formatMoney = (value: number): string => {
        return new Intl.NumberFormat("en-US", {
            style: "currency",
            currency: item.securityIdentifier.currency
        }).format(value);
    };

    return (
        <div className="
            flex flex-col
            w-full
            bg-surface
            border border-gray-700
            rounded-xl
            text-white
            overflow-hidden
            transition-all duration-200
            mb-5
        ">

            {/* TRADER HEADER */}

            <div className="flex justify-between items-center p-5">

                <div>
                    <h2 className="text-2xl font-bold tracking-wide">
                        {item.securityIdentifier.tickerSymbol}
                    </h2>

                    <p className="text-xs text-muted mt-1">
                        {item.securityIdentifier.isin}
                    </p>
                </div>

                <span className="
                    bg-sage
                    border border-green-500/20
                    text-sidebar
                    text-xs font-medium
                    px-3 py-1.5
                    rounded-lg
                ">
                    {item.algorithmType}
                </span>

            </div>

            {/* TRADER STATISTICS */}

            <div className="
                grid grid-cols-2
                gap-3 px-5 pb-5
            ">

                <DashboardCard title = "Available Capital"
                               value = {`${formatMoney(item.availableCapital)}`}
                               className = "bg-teal"
                />

                {item.reservedCapital !== 0.0 && (
                    <DashboardCard title = {"Reserved Capital"}
                                   value = {`${formatMoney(item.reservedCapital)}`}
                                   className = "bg-teal"
                    />
                )}

                <DashboardCard title = "Total Shares"
                               value = {`${item.holdings.reduce(
                                   (total, holding) => total + holding.amount,
                                   0
                               )}`}
                               className = "bg-teal"
                />
            </div>

            {/* HOLDINGS */}

            <div className="p-5">

                <div className="flex justify-between items-center mb-4">
                    <h3 className="text-sm font-semibold">
                        Holdings
                    </h3>

                    <span className="
                        text-xs text-primary
                        bg-teal
                        px-2 py-1 rounded-md
                    ">
                        {item.holdings.length} positions
                    </span>
                </div>

                {item.holdings.length === 0 ? (

                    <div className="
                        rounded-lg py-6
                        text-center text-sm text-primary
                    ">
                        No open positions
                    </div>

                ) : (

                    <div className="
                        max-h-56 overflow-y-auto
                        rounded-lg
                    ">

                        <table className="w-full text-sm border-b border-teal">

                            <thead className="
                                sticky top-0
                                bg-teal text-gray-400
                            ">
                            <tr>
                                <th className="text-left p-3 font-medium">
                                    Amount
                                </th>

                                <th className="text-right p-3 font-medium">
                                    Entry Price
                                </th>

                                <th className="text-right p-3 font-medium">
                                    Value
                                </th>
                            </tr>
                            </thead>

                            <tbody>
                            {item.holdings.map((holding) => (
                                <tr
                                    key={holding.id}
                                    className="
                                            border-t border-gray-800
                                            transition-colors
                                        "
                                >
                                    <td className="p-3">
                                        {holding.amount}
                                    </td>

                                    <td className="p-3 text-right">
                                        {formatMoney(holding.entryPrice)}
                                    </td>

                                    <td className="p-3 text-right text-green-400">
                                        {formatMoney(
                                            holding.amount * holding.entryPrice
                                        )}
                                    </td>
                                </tr>
                            ))}
                            </tbody>

                        </table>

                    </div>
                )}

            </div>
        </div>
    );
}