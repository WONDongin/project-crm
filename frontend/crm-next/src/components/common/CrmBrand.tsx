import Image from "next/image";
import Link from "next/link";
import theme from "@/styles/CrmTheme.module.css";

type CrmBrandProps = {
  href?: string;
  label?: string;
  light?: boolean;
};

export default function CrmBrand({ href, label, light = false }: CrmBrandProps) {
  const className = light ? `${theme.brand} ${theme.brandLight}` : theme.brand;
  const content = (
    <>
      <Image src="/crm-icon.png" alt="" width={32} height={32} />
      <span className={theme.controlText}>DIHS <span className={theme.brandAccent}>CRM</span></span>
    </>
  );

  return href ? (
    <Link href={href} className={className} aria-label={label ?? "DIHS CRM 홈"}>{content}</Link>
  ) : <div className={className}>{content}</div>;
}
