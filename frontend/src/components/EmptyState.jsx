import SafeAgriImage from './SafeAgriImage';

export default function EmptyState({
  icon: Icon,
  title,
  description,
  action,
  image,
  imageAlt,
  fallbackImage,
}) {
  return (
    <div className="kn-card kn-grain-pattern p-6 sm:p-8 text-center flex flex-col items-center justify-center">
      {image && (
        <div className="relative w-full max-w-xs aspect-[16/9] rounded-xl overflow-hidden border border-[#C5AE82]/70 mb-4 shadow-sm bg-[#164E4A]">
          <SafeAgriImage
            src={image}
            fallbackSrc={fallbackImage}
            alt={imageAlt || title}
            loading="lazy"
            className="h-full w-full object-cover"
          />
          <div className="absolute inset-0 bg-gradient-to-t from-[#164E4A]/45 via-transparent to-transparent" />
        </div>
      )}
      {Icon && (
        <div className="h-12 w-12 rounded-2xl bg-[#164E4A] text-[#E8DCC4] flex items-center justify-center mb-3 shadow-sm">
          <Icon className="h-6 w-6" />
        </div>
      )}
      <h3 className="text-base font-bold text-[#164E4A]">{title}</h3>
      {description && <p className="mt-1 text-sm text-[#657C52] max-w-md">{description}</p>}
      {action && <div className="mt-4">{action}</div>}
    </div>
  );
}
