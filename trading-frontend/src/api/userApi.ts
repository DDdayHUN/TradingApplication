import {apiGet, apiPost} from "./apiClient.ts";
import type {User} from "../models/User.ts";


export function getCurrentUser(): Promise<User> {
    return apiGet<User>("/api/user");
}

export function createUser(): Promise<User> {
    return apiPost<User>("/api/user", null);
}