import type SecurityIdentifier from "./SecurityIdentifier.ts";
import type SecurityHolding from "./SecurityHolding.ts";

export interface Trader {
    id: string;
    securityIdentifier: SecurityIdentifier;
    availableCapital: number;
    holdings: SecurityHolding[];
    algorithmType: string;
    reservedCapital: number;
    capital: number;
}