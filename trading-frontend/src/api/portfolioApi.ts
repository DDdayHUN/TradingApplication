import {apiGet} from "./apiClient.ts";
import type Portfolio from "../models/Portfolio.ts";

export function getPortfolio(): Promise<Portfolio> {
    return apiGet<Portfolio>(`/api/portfolio`)
}