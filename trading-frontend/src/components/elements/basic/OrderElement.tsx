import type {ReactElement} from "react";
import type Order from "../../../models/Order.ts";

interface OrderElementProps {
    item: Order
}

export default function OrderElement({item}: OrderElementProps): ReactElement{
    return (
        <div className = {`w-40 h-30 flex flex-col justify-center items-center
         ${item.signal === "Buy" ? "bg-green-800" : "bg-red-900"}
         m-1 rounded-xl
         `}>
            <div className = "text-3xl">
                {item.securityIdentifier.tickerSymbol}
            </div>
            <div className = "">
                Vol: {item.amount}
            </div>
            <div className = "flex flex-col text-[11px]">
                <p>Date: {item.timestamp.slice(0,10)}</p>
                <p>Time: {item.timestamp.slice(11, 22)}</p>
            </div>
        </div>
    )
}