import type { Metadata } from "next";
import { Workbench } from "@/components/workbench/workbench";
import { catalogStatuses } from "@/lib/catalog";

export const metadata: Metadata = {
  title: "Components, live",
  alternates: { canonical: "/workbench" },
  description: "Every Cabin kit component, live: pick a look and a drive state and use it.",
};

export default function WorkbenchPage() {
  return <Workbench statuses={catalogStatuses()} />;
}
