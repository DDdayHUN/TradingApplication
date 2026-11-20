import type { ReactElement } from "react";
import type { Trader } from "../../../models/Trader.ts";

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
            bg-gray-900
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

                    <p className="text-xs text-gray-500 mt-1">
                        {item.securityIdentifier.isin}
                    </p>
                </div>

                <span className="
                    bg-green-500/10
                    border border-green-500/20
                    text-green-400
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

                <div className="bg-gray-800 rounded-lg p-4">
                    <p className="text-xs text-gray-400 mb-2">
                        Available Capital
                    </p>

                    <p className="text-xl font-semibold">
                        {formatMoney(item.availableCapital)}
                    </p>
                </div>

                <div className="bg-gray-800 rounded-lg p-4">
                    <p className="text-xs text-gray-400 mb-2">
                        Total Shares
                    </p>

                    <p className="text-xl font-semibold">
                        {item.holdings.reduce(
                            (total, holding) => total + holding.amount,
                            0
                        )}
                    </p>
                </div>

            </div>

            {/* HOLDINGS */}

            <div className="border-t border-gray-700 p-5">

                <div className="flex justify-between items-center mb-4">
                    <h3 className="text-sm font-semibold">
                        Holdings
                    </h3>

                    <span className="
                        text-xs text-gray-400
                        bg-gray-800
                        px-2 py-1 rounded-md
                    ">
                        {item.holdings.length} positions
                    </span>
                </div>

                {item.holdings.length === 0 ? (

                    <div className="
                        border border-dashed border-gray-700
                        rounded-lg py-6
                        text-center text-sm text-gray-500
                    ">
                        No open positions
                    </div>

                ) : (

                    <div className="
                        max-h-56 overflow-y-auto
                        rounded-lg
                        border border-gray-700
                    ">

                        <table className="w-full text-sm">

                            <thead className="
                                sticky top-0
                                bg-gray-800 text-gray-400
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

            {/* FOOTER */}

            <div className="
                mt-auto px-5 py-3
                border-t border-gray-800
                text-[10px] text-gray-500
                truncate
            "
                 title={item.id}
            >
                ID: {item.id}
            </div>

        </div>
    );
}