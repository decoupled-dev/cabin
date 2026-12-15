"use client";

import { usePathname } from "next/navigation";
import { useEffect } from "react";

/*
 * Reports the path of each page view to /api/activity. The server records it
 * only for signed-in visitors; for everyone else it returns before touching
 * the database.
 */
export function ActivityBeacon() {
  const pathname = usePathname();
  useEffect(() => {
    if (!pathname || pathname.startsWith("/insights")) return;
    navigator.sendBeacon?.("/api/activity", new Blob([pathname], { type: "text/plain" }));
  }, [pathname]);
  return null;
}
