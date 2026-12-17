import {apiGet} from "./apiClient.ts";
import type Order from "../models/Order.ts";

export function getOrders(): Promise<Order[]>{
    return apiGet<Order[]>(`/api/ibkr/order`);
}

export function getOrder(orderId: string): Promise<Order> {
    return apiGet(`/api/ibkr/order/${orderId}`);
}