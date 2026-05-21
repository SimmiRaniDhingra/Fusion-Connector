// Placeholder session helper — replace with NextAuth or SAML provider in production
export function getServerSession() {
  return {
    tenantId: process.env.IMS_TENANT_ID ?? '',
    role: 'TENANT_ADMIN',
  }
}
