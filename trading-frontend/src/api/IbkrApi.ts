import {apiGet, apiPost} from "./apiClient.ts";
import type IbkrAccountSummary from "../models/IbkrAccountSummary.ts";

export function isIbkrConnected(): Promise<boolean> {
    return apiGet("/api/ibkr/status");
}

export function getIbkrAccountSummary(): Promise<IbkrAccountSummary>{
    return apiGet("/api/ibkr/analytics");
}

export function postIbkrUser(accountId: string): Promise<boolean> {
    return apiPost("/api/ibkr/user/create", {accountId})
}