import { useState } from 'react';
import fallbackFarmerImg from '../assets/indian-farmer-hero.jpg';

export default function SafeAgriImage({
  src,
  fallbackSrc = fallbackFarmerImg,
  alt = '',
  className = '',
  loading = 'lazy',
  decoding = 'async',
  ...rest
}) {
  const [failedSrc, setFailedSrc] = useState(null);
  const resolvedSrc = !src || failedSrc === src ? fallbackSrc : src;

  return (
    <img
      src={resolvedSrc}
      alt={alt}
      loading={loading}
      decoding={decoding}
      onError={() => {
        if (src && failedSrc !== src && resolvedSrc !== fallbackSrc) {
          setFailedSrc(src);
        }
      }}
      className={className}
      {...rest}
    />
  );
}
