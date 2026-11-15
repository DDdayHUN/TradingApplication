import type SecurityIdentifier from "./SecurityIdentifier.ts";

export default interface Order {
    id: string;
    securityIdentifier: SecurityIdentifier,
    signal: string;
    amount: number;
    atPrice: number;
    timestamp: string;
}