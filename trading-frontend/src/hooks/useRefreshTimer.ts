import {useEffect} from "react";

export default function useRefreshTimer(
    refresh:() => Promise<void>,
    interval: number = 5000,
    enabled: boolean = true
): void {
    useEffect(() => {
        if (!enabled) return;

        let active = true;
        let timer: ReturnType<typeof setTimeout>;

        const execute = async () => {
            try{
                await refresh();
            } catch (error) {
                console.error("Refresh failed", error);
            }finally {
                if(active) timer = setTimeout(execute, interval);
            }
        }

        void execute();

        return () => {
            active = false;
            clearTimeout(timer);
        }
    },[refresh, interval, enabled]);
}