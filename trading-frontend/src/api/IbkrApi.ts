import {apiGet } from "./apiClient.ts";
import type IbkrAccountSummary from "../models/IbkrAccountSummary.ts";

export function isIbkrConnected(): Promise<boolean> {
    return apiGet("/api/ibkr/status");
}

export function getIbkrAccountSummary(): Promise<IbkrAccountSummary>{
    return apiGet("/api/ibkr/analytics");
}