import {apiGet} from "./apiClient.ts";
import type Order from "../models/Order.ts";

export function getOrders(): Promise<Order[]>{
    return apiGet<Order[]>(`/api/order`);
}