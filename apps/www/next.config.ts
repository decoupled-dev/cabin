import type { NextConfig } from "next";

const nextConfig: NextConfig = {
  // Routes from the previous site map, kept so old links land somewhere useful.
  async redirects() {
    return [
      { source: "/foundations", destination: "/looks", permanent: true },
      { source: "/components", destination: "/kit", permanent: true },
      { source: "/use-cases", destination: "/#safety", permanent: true },
      { source: "/compliance", destination: "/#safety", permanent: true },
    ];
  },
};

export default nextConfig;
