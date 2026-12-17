import type {ReactElement} from "react";
import {useParams} from "react-router";
import useCurrentOrder from "../hooks/useCurrentOrder.ts";
import DashboardCard from "../components/elements/card/DashboardCard.tsx";
import Header from "../components/elements/basic/header/Header.tsx";

export default function OrderPage() : ReactElement {
    // ============================================================
    // Field(s)
    // ============================================================
    const {orderId} = useParams<{orderId: string}>();

    if(!orderId) {
        return(
            <>
                <div>
                    Invalid order ID
                </div>
            </>
        )
    }

    const {order} = useCurrentOrder(orderId);

    return(
        <>
            <Header title={"Security"} />
            <div className = "flex flex-row flex-wrap w-full h-min-full gap-3">
                <DashboardCard title={"ISIN"} value={order?.securityIdentifier.isin} className={"w-60"} />
                <DashboardCard title={"Symbol"} value={order?.securityIdentifier.tickerSymbol} className={"w-60"} />
                <DashboardCard title={"Currency"} value={order?.securityIdentifier.currency} className={"w-60"} />
            </div>

            <Header title={"Alg Info"} />
            <div className = "flex flex-row flex-wrap w-full h-min-full gap-3">
                <DashboardCard title={"Signal"} value={order?.signal} className={"w-60"} />
                <DashboardCard title={"Signal quantity"} value={order?.amount} className={"w-60"} />
                <DashboardCard title={"Signal price"} value={order?.atPrice} className={"w-60"} />
            </div>
            <Header title={"Ibkr Info"} />
            <div className = "flex flex-row flex-wrap w-full h-min-full gap-3">
                <DashboardCard title={"Filled quantity"} value={order?.filledQuantity} className={"w-60"} />
                <DashboardCard title={"Average fill price"} value={order?.averageFillPrice} className={"w-60"} />
                <DashboardCard title={"Status"} value={order?.status} className={"w-60"} />
            </div>
            <p className={"text-[11px]"}>{order?.timestamp}</p>
        </>
    )
}