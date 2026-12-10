import { useEffect, useState } from 'react';
import { resolveUploadUrl } from '../services/api/userProfileApi';
import { getInitials } from '../utils/cricketConstants';

export default function UserAvatar({ user, size, className = '', style = {} }) {
  const [broken, setBroken] = useState(false);
  const rawUrl = user?.profilePictureUrl || user?.avatarUrl || user?.profileImageUrl || '';
  const src = !broken ? resolveUploadUrl(rawUrl) : '';
  const displayName = user?.fullName?.trim() || user?.username || 'Account';

  useEffect(() => {
    setBroken(false);
  }, [rawUrl]);

  const sizeStyle = size
    ? {
        width: size,
        height: size,
        fontSize: Math.max(11, Math.round(size * 0.36)),
        ...style,
      }
    : style;

  return (
    <span className={className} style={sizeStyle} aria-hidden="true">
      {src ? (
        <img
          src={src}
          alt={displayName}
          style={{
            width: '100%',
            height: '100%',
            objectFit: 'cover',
            borderRadius: 'inherit',
            display: 'block',
          }}
          onError={() => setBroken(true)}
        />
      ) : (
        getInitials(displayName)
      )}
    </span>
  );
}
