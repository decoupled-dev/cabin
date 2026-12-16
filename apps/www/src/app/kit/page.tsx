import type { Metadata } from "next";
import { CatalogIndex } from "@/components/catalog-index";
import { KitGallery } from "@/components/kit-gallery";
import { PageHead } from "@/components/section";
import { CATALOG } from "@/lib/catalog";

export const metadata: Metadata = {
  title: "UI kit: primitives, cards and screens",
  alternates: { canonical: "/kit" },
  description:
    "The Cabin UI kit in three tiers: primitives, cards and reference screens. Compose on Material 3, gated by the Restriction Engine, themed by the look presets.",
};

export default function KitPage() {
  return (
    <>
      <PageHead
        eyebrow="Kit · Experimental"
        title="Primitives, cards, screens."
        body={`A Material 3 Compose kit built for the car: bigger targets, fewer states, honest data. ${CATALOG.built} of ${CATALOG.total} catalog components are built, ${CATALOG.bothStacks} with a Views twin. Every specimen here is live.`}
      />
      <KitGallery />
      <CatalogIndex />
    </>
  );
}
