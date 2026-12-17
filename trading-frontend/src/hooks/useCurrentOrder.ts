import type Order from "../models/Order.ts";
import {useEffect, useState} from "react";
import {getOrder} from "../api/orderApi.ts";

export default function useCurrentOrder(orderId: string) {
    // ============================================================
    // Field(s)
    // ============================================================

    const [order, setOrder] = useState<Order | null>(null);

    // ============================================================
    // UseEffect(s)
    // ============================================================

    useEffect(() => {
        getOrder(orderId).then( order => {
            setOrder(order);
        });
    }, [orderId]);

    // ============================================================
    // Return
    // ============================================================
    return {order};
}