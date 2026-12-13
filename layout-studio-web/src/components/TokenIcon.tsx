import React from 'react';
import {
  ArrowLeft,
  Bookmark,
  Camera,
  Captions,
  Cast,
  ChevronDown,
  Cpu,
  FlipHorizontal,
  Info,
  Layers,
  LayoutGrid,
  ListMusic,
  Lock,
  Maximize2,
  MoreVertical,
  Pause,
  PictureInPicture2,
  Pin,
  Play,
  Repeat,
  RotateCw,
  Share2,
  Shuffle,
  SkipBack,
  SkipForward,
  Sliders,
  Sparkles,
  Volume2,
  Gauge,
  Headphones,
  RotateCcw,
  Plus,
  Minus,
  MoveHorizontal,
} from 'lucide-react';

interface TokenIconProps {
  canonicalId: string;
  size?: number;
  color?: string;
}

export const TokenIcon: React.FC<TokenIconProps> = ({
  canonicalId,
  size = 18,
  color = 'currentColor',
}) => {
  const props = { size, color, strokeWidth: 2 };

  switch (canonicalId) {
    case 'back':
      return <ArrowLeft {...props} />;
    case 'play_pause':
      return <Play {...props} />;
    case 'prev':
      return <SkipBack {...props} />;
    case 'next':
      return <SkipForward {...props} />;
    case 'seek_back_10':
      return <RotateCcw {...props} />;
    case 'seek_fwd_10':
      return <RotateCw {...props} />;
    case 'shuffle':
      return <Shuffle {...props} />;
    case 'loop':
      return <Repeat {...props} />;
    case 'speed':
      return <Gauge {...props} />;
    case 'mute':
      return <Volume2 {...props} />;
    case 'overflow_menu':
      return <MoreVertical {...props} />;
    case 'lock':
      return <Lock {...props} />;
    case 'cast':
      return <Cast {...props} />;
    case 'hw_decoder':
      return <Cpu {...props} />;
    case 'subtitles':
      return <Captions {...props} />;
    case 'audio_track':
      return <Headphones {...props} />;
    case 'aspect_ratio':
      return <Maximize2 {...props} />;
    case 'rotate':
      return <RotateCw {...props} />;
    case 'bookmark':
      return <Bookmark {...props} />;
    case 'chapters':
      return <Layers {...props} />;
    case 'playlist':
      return <ListMusic {...props} />;
    case 'equalizer':
      return <Sliders {...props} />;
    case 'pip':
      return <PictureInPicture2 {...props} />;
    case 'background_play':
      return <Pause {...props} />;
    case 'screenshot':
      return <Camera {...props} />;
    case 'video_rotation_flip':
      return <FlipHorizontal {...props} />;
    case 'interface_layout':
      return <LayoutGrid {...props} />;
    case 'media_info':
      return <Info {...props} />;
    case 'share':
      return <Share2 {...props} />;
    case 'dropdown_chevron':
      return <ChevronDown {...props} />;
    case 'quick_actions':
      return <Sparkles {...props} />;
    case 'floating_pin':
      return <Pin {...props} />;
    case 'super_button':
      return <Sparkles {...props} />;
    case 'island_container':
      return <LayoutGrid {...props} />;
    case 'custom_slider':
      return <MoveHorizontal {...props} />;
    case 'custom_stepper':
      return (
        <span style={{ display: 'inline-flex', alignItems: 'center', gap: 2 }}>
          <Minus size={Math.max(10, size - 4)} color={color} />
          <Plus size={Math.max(10, size - 4)} color={color} />
        </span>
      );
    default:
      return <Sparkles {...props} />;
  }
};
