import {useEffect, useState} from "react";
import type {User} from "../models/User.ts";
import {getCurrentUser} from "../api/userApi.ts";

export default function useCurrentUser() {
    // ============================================================
    // Field(s)
    // ============================================================
    const [user, setUser] = useState<User | null>(null);

    // ============================================================
    // UseEffect(s)
    // ============================================================

    useEffect(() => {
         getCurrentUser().then(setUser)
    }, []);

    return {user};
}