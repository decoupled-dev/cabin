import type {SidebarsConfig} from '@docusaurus/plugin-content-docs';

/**
 * Thin docs shell IA — subset of repo `docs/` aligned with site-plan.md.
 * Full catalog / interactive demos are not in this shell.
 */
const sidebars: SidebarsConfig = {
  foundationsSidebar: [
    {
      type: 'category',
      label: 'Foundations',
      collapsed: false,
      items: [
        'design-language/foundations',
        'design-language/README',
        'product/pillars',
        'product/stance',
      ],
    },
  ],

  stylesSidebar: [
    {
      type: 'category',
      label: 'Styles',
      collapsed: false,
      items: [
        'design-language/tokens',
        'design-language/token-schema',
      ],
    },
  ],

  complianceSidebar: [
    {
      type: 'category',
      label: 'Compliance',
      collapsed: false,
      link: {
        type: 'doc',
        id: 'compliance/README',
      },
      items: [
        'compliance/restriction-states',
        'compliance/driving-restrictions',
        'compliance/ux-restrictions',
        'compliance/accessibility-glanceability',
        'compliance/safety-critical',
        'compliance/checklist',
      ],
    },
  ],

  developSidebar: [
    {
      type: 'category',
      label: 'Platforms',
      collapsed: false,
      items: [
        'platforms/compose',
        'components/kit-primitives',
        'platforms/views',
        'platforms/rotary',
        'platforms/soong',
      ],
    },
    {
      type: 'category',
      label: 'Adoption',
      collapsed: false,
      items: [
        'adoption/integration',
        'adoption/build-tree',
        'adoption/theme-kit',
        'adoption/packaging',
        'adoption/migration',
        'adoption/car-ui-lib-migration',
        'adoption/aosp-upstream',
      ],
    },
    {
      type: 'category',
      label: 'Reference',
      collapsed: true,
      items: [
        'architecture',
        'api-contracts',
        'mvp',
        'pre-implementation',
        'support-matrix',
        'quality',
        'releasing',
        'adr/README',
        'adr/material3-looks-and-tiers',
        'adr/catalog-and-domain-scope',
        'adr/cabin-car-adapter-module',
        'adr/scalable-ui-panel-hosting',
        'adr/release-and-support-policy',
        'roadmap',
        'plan/README',
        'plan/components',
        'plan/marketing-site',
        'website/site-plan',
        'contributing',
      ],
    },
  ],
};

export default sidebars;
