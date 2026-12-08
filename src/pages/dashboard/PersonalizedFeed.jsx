import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  Activity,
  AlertCircle,
  Calendar,
  Heart,
  ImagePlus,
  MessageSquare,
  Pencil,
  Radio,
  Send,
  Trash2,
  Trophy,
  Users,
  X,
} from 'lucide-react';
import LoadingSkeleton from '../../components/LoadingSkeleton';
import { useAuth } from '../../context/AuthContext';
import { fetchPersonalizedFeedApi, resolveUploadUrl } from '../../services/api/userProfileApi';
import { fetchFollowingApi } from '../../services/api/notificationsApi';
import { fetchMatches } from '../../services/api/matchesApi';
import { fetchTeams } from '../../services/api/teamsApi';
import {
  addCommentPostApi,
  createCommunityPostApi,
  deleteCommunityCommentApi,
  deleteCommunityPostApi,
  fetchCommunityPostsApi,
  toggleLikePostApi,
  updateCommunityPostApi,
  uploadCommunityImageApi,
} from '../../services/api/communityApi';
import { getInitials } from '../../utils/cricketConstants';
import '../../styles/dashboard.css';

const FILTERS = ['ALL', 'LIVE', 'UPCOMING', 'COMPLETED', 'TEAMS', 'PLAYERS'];

const POST_CATEGORIES = [
  { value: 'GENERAL', label: 'Community Post' },
  { value: 'ACHIEVEMENT', label: 'Player Achievement' },
  { value: 'MATCH_RESULT', label: 'Match Result Share' },
  { value: 'CLUB_ANNOUNCEMENT', label: 'Club Announcement' },
];

function formatPostTime(iso) {
  if (!iso) return '';
  const d = new Date(iso);
  return Number.isNaN(d.getTime()) ? '' : d.toLocaleString();
}

export default function PersonalizedFeed() {
  const { user, isAuthenticated } = useAuth();
  const [filter, setFilter] = useState('ALL');
  const [feed, setFeed] = useState(null);
  const [following, setFollowing] = useState({ teams: [], players: [] });
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  // Community Posts state
  const [postCategoryFilter, setPostCategoryFilter] = useState('ALL');
  const [posts, setPosts] = useState([]);
  const [postsLoading, setPostsLoading] = useState(true);
  const [matchesPool, setMatchesPool] = useState([]);
  const [teamsPool, setTeamsPool] = useState([]);

  const [newCategory, setNewCategory] = useState('GENERAL');
  const [newTitle, setNewTitle] = useState('');
  const [newContent, setNewContent] = useState('');
  const [newImageUrl, setNewImageUrl] = useState('');
  const [uploadingImage, setUploadingImage] = useState(false);
  const [relatedMatchId, setRelatedMatchId] = useState('');
  const [relatedTeamId, setRelatedTeamId] = useState('');
  const [submittingPost, setSubmittingPost] = useState(false);
  const [editingPostId, setEditingPostId] = useState(null);
  const [editDraft, setEditDraft] = useState({ category: 'GENERAL', title: '', content: '', imageUrl: '' });
  const [commentDrafts, setCommentDrafts] = useState({});
  const [openComments, setOpenComments] = useState({});

  const loadPosts = useCallback(async () => {
    setPostsLoading(true);
    try {
      const res = await fetchCommunityPostsApi({
        category: postCategoryFilter === 'ALL' ? undefined : postCategoryFilter,
        size: 20,
      });
      setPosts(res?.items || []);
    } catch {
      setPosts([]);
    } finally {
      setPostsLoading(false);
    }
  }, [postCategoryFilter]);

  useEffect(() => {
    loadPosts();
  }, [loadPosts]);

  useEffect(() => {
    fetchMatches({ size: 20 })
      .then((res) => setMatchesPool(res?.items || []))
      .catch(() => setMatchesPool([]));
    fetchTeams({ size: 30 })
      .then((res) => setTeamsPool(res?.items || []))
      .catch(() => setTeamsPool([]));
    if (isAuthenticated) {
      fetchFollowingApi()
        .then((data) => setFollowing(data || { teams: [], players: [] }))
        .catch(() => setFollowing({ teams: [], players: [] }));
    }
  }, [isAuthenticated]);

  useEffect(() => {
    let active = true;
    setLoading(true);
    setError('');
    fetchPersonalizedFeedApi(filter)
      .then((data) => {
        if (active) setFeed(data);
      })
      .catch((err) => {
        if (active) setError(err.normalizedMessage || 'Unable to load personalized feed.');
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, [filter]);

  const handleCreatePost = async (e) => {
    e.preventDefault();
    if (!newContent.trim()) return;
    setSubmittingPost(true);
    setError('');
    try {
      const created = await createCommunityPostApi({
        category: newCategory,
        title: newTitle.trim() || undefined,
        content: newContent.trim(),
        imageUrl: newImageUrl || undefined,
        relatedMatchId: relatedMatchId ? Number(relatedMatchId) : undefined,
        relatedTeamId: relatedTeamId ? Number(relatedTeamId) : undefined,
      });
      setPosts((prev) => [created, ...prev]);
      setNewTitle('');
      setNewContent('');
      setNewImageUrl('');
      setRelatedMatchId('');
      setRelatedTeamId('');
    } catch (err) {
      setError(err.normalizedMessage || 'Unable to publish post.');
    } finally {
      setSubmittingPost(false);
    }
  };

  const handleUploadImage = async (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    setUploadingImage(true);
    setError('');
    try {
      const res = await uploadCommunityImageApi(file);
      if (res?.url) {
        setNewImageUrl(res.url);
      }
    } catch (err) {
      setError(err.normalizedMessage || 'Unable to upload image.');
    } finally {
      setUploadingImage(false);
      e.target.value = '';
    }
  };

  const handleToggleLike = async (postId) => {
    try {
      const updated = await toggleLikePostApi(postId);
      setPosts((prev) => prev.map((p) => (p.id === postId ? updated : p)));
    } catch (err) {
      setError(err.normalizedMessage || 'Unable to update reaction.');
    }
  };

  const handleAddComment = async (e, postId) => {
    e.preventDefault();
    const text = (commentDrafts[postId] || '').trim();
    if (!text) return;
    try {
      const updated = await addCommentPostApi(postId, text);
      setPosts((prev) => prev.map((p) => (p.id === postId ? updated : p)));
      setCommentDrafts((prev) => ({ ...prev, [postId]: '' }));
      setOpenComments((prev) => ({ ...prev, [postId]: true }));
    } catch (err) {
      setError(err.normalizedMessage || 'Unable to add comment.');
    }
  };

  const handleDeleteComment = async (postId, commentId) => {
    try {
      await deleteCommunityCommentApi(postId, commentId);
      setPosts((prev) =>
        prev.map((p) =>
          p.id === postId
            ? {
                ...p,
                comments: (p.comments || []).filter((c) => c.id !== commentId),
                commentsCount: Math.max(0, (p.commentsCount || 1) - 1),
              }
            : p
        )
      );
    } catch (err) {
      setError(err.normalizedMessage || 'Unable to delete comment.');
    }
  };

  const startEditPost = (post) => {
    setEditingPostId(post.id);
    setEditDraft({
      category: post.category || 'GENERAL',
      title: post.title || '',
      content: post.content || '',
      imageUrl: post.imageUrl || '',
    });
  };

  const handleSaveEdit = async (postId) => {
    if (!editDraft.content.trim()) return;
    try {
      const updated = await updateCommunityPostApi(postId, {
        category: editDraft.category,
        title: editDraft.title.trim() || null,
        content: editDraft.content.trim(),
        imageUrl: editDraft.imageUrl || null,
      });
      setPosts((prev) => prev.map((p) => (p.id === postId ? updated : p)));
      setEditingPostId(null);
    } catch (err) {
      setError(err.normalizedMessage || 'Unable to update post.');
    }
  };

  const handleDeletePost = async (postId) => {
    try {
      await deleteCommunityPostApi(postId);
      setPosts((prev) => prev.filter((p) => p.id !== postId));
    } catch (err) {
      setError(err.normalizedMessage || 'Unable to delete post.');
    }
  };

  const liveMatches = feed?.liveMatches || [];
  const upcomingMatches = feed?.upcomingMatches || [];
  const completedMatches = feed?.completedMatches || [];
  const playerPerformances = feed?.playerPerformances || [];
  const tournamentUpdates = feed?.tournamentUpdates || [];

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: '1.25rem' }}>
      <div className="dash-panel">
        <div className="dash-panel__header">
          <div>
            <h1 className="dash-panel__title">Community & Personalized Feed</h1>
            <p className="team-card__summary">
              Share match results, player achievements, and club announcements, and follow live cricket updates.
            </p>
          </div>
          <div style={{ display: 'flex', gap: '0.5rem', flexWrap: 'wrap' }}>
            <Link to="/dashboard/profile" className="btn btn-secondary">
              My Profile
            </Link>
            <Link to="/dashboard/favorites/teams" className="btn btn-secondary">
              <Users size={15} /> Following ({(following.teams?.length || 0) + (following.players?.length || 0) + (following.tournaments?.length || 0)})
            </Link>
          </div>
        </div>

        <div style={{ display: 'flex', gap: '0.5rem', flexWrap: 'wrap' }}>
          {FILTERS.map((f) => (
            <button
              key={f}
              type="button"
              className={`btn btn-sm ${filter === f ? 'btn-primary' : 'btn-secondary'}`}
              onClick={() => setFilter(f)}
            >
              {f === 'ALL' ? 'All' : f.charAt(0) + f.slice(1).toLowerCase()}
            </button>
          ))}
        </div>
      </div>

      {error && (
        <div className="auth-alert auth-alert--error" role="alert">
          <AlertCircle size={18} className="auth-alert__icon" />
          <span>{error}</span>
        </div>
      )}

      {/* Community Post Composer */}
      {isAuthenticated && (
        <section className="dash-panel" aria-label="Create Community Post">
          <div className="dash-panel__header">
            <h2 className="dash-panel__title">Share with the Community</h2>
          </div>
          <form onSubmit={handleCreatePost} style={{ display: 'flex', flexDirection: 'column', gap: '0.75rem' }}>
            <div className="teams-filter-grid" style={{ gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))' }}>
              <select
                value={newCategory}
                onChange={(e) => setNewCategory(e.target.value)}
                aria-label="Post category"
                className="teams-filter-select"
              >
                {POST_CATEGORIES.map((c) => (
                  <option key={c.value} value={c.value}>
                    {c.label}
                  </option>
                ))}
              </select>

              <input
                type="text"
                value={newTitle}
                onChange={(e) => setNewTitle(e.target.value)}
                placeholder="Headline (optional)"
                maxLength={160}
                className="teams-filter-select"
              />

              {newCategory === 'MATCH_RESULT' && (
                <select
                  value={relatedMatchId}
                  onChange={(e) => setRelatedMatchId(e.target.value)}
                  aria-label="Tag match"
                  className="teams-filter-select"
                >
                  <option value="">Tag a Match (optional)</option>
                  {matchesPool.map((m) => (
                    <option key={m.id} value={m.id}>
                      {m.team1Name} vs {m.team2Name} ({m.status})
                    </option>
                  ))}
                </select>
              )}

              {newCategory === 'CLUB_ANNOUNCEMENT' && (
                <select
                  value={relatedTeamId}
                  onChange={(e) => setRelatedTeamId(e.target.value)}
                  aria-label="Tag team or club"
                  className="teams-filter-select"
                >
                  <option value="">Tag Team / Club (optional)</option>
                  {teamsPool.map((t) => (
                    <option key={t.id} value={t.id}>
                      {t.name}
                    </option>
                  ))}
                </select>
              )}
            </div>

            <textarea
              value={newContent}
              onChange={(e) => setNewContent(e.target.value)}
              rows={3}
              maxLength={1500}
              required
              placeholder="Write a match recap, celebrate a milestone, or post a club announcement..."
              className="auth-input"
              style={{ resize: 'vertical' }}
            />

            {newImageUrl && (
              <div style={{ position: 'relative', display: 'inline-block', maxWidth: '280px' }}>
                <img
                  src={resolveUploadUrl(newImageUrl)}
                  alt="Post attachment preview"
                  style={{ width: '100%', borderRadius: '8px', maxHeight: '180px', objectFit: 'cover' }}
                />
                <button
                  type="button"
                  className="btn btn-sm btn-secondary"
                  onClick={() => setNewImageUrl('')}
                  style={{ position: 'absolute', top: '6px', right: '6px' }}
                  aria-label="Remove attached image"
                >
                  <X size={14} />
                </button>
              </div>
            )}

            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: '0.75rem', flexWrap: 'wrap' }}>
              <label className="btn btn-sm btn-secondary" style={{ cursor: 'pointer' }}>
                <ImagePlus size={15} /> {uploadingImage ? 'Uploading...' : 'Attach Image'}
                <input
                  type="file"
                  accept="image/*"
                  onChange={handleUploadImage}
                  disabled={uploadingImage}
                  style={{ display: 'none' }}
                />
              </label>

              <button type="submit" className="btn btn-primary" disabled={submittingPost || uploadingImage || !newContent.trim()}>
                <Send size={15} /> {submittingPost ? 'Publishing...' : 'Publish Post'}
              </button>
            </div>
          </form>
        </section>
      )}

      {/* Community Feed */}
      <section className="dash-panel" aria-label="Community Posts">
        <div className="dash-panel__header">
          <h2 className="dash-panel__title">Community Posts</h2>
          <div style={{ display: 'flex', gap: '0.4rem', flexWrap: 'wrap' }}>
            {[{ value: 'ALL', label: 'All' }, ...POST_CATEGORIES].map((c) => (
              <button
                key={c.value}
                type="button"
                className={`btn btn-sm ${postCategoryFilter === c.value ? 'btn-primary' : 'btn-secondary'}`}
                onClick={() => setPostCategoryFilter(c.value)}
              >
                {c.label}
              </button>
            ))}
          </div>
        </div>

        {postsLoading ? (
          <LoadingSkeleton count={2} />
        ) : posts.length === 0 ? (
          <p className="team-card__summary">
            No community posts yet for this category. Be the first to share a match result, milestone, or club update!
          </p>
        ) : (
          <div style={{ display: 'flex', flexDirection: 'column', gap: '1rem' }}>
            {posts.map((post) => {
              const canDelete =
                user &&
                (user.id === post.authorId ||
                  String(user.accountRole || user.role || '').toUpperCase() === 'ADMIN');
              const showComments = !!openComments[post.id];
              return (
                <article
                  key={post.id}
                  className="request-row"
                  style={{ flexDirection: 'column', alignItems: 'stretch', gap: '0.75rem' }}
                >
                  <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: '0.75rem', flexWrap: 'wrap' }}>
                    <div style={{ display: 'flex', alignItems: 'center', gap: '0.65rem' }}>
                      {post.authorAvatarUrl ? (
                        <img
                          src={resolveUploadUrl(post.authorAvatarUrl)}
                          alt={post.authorName}
                          style={{ width: '36px', height: '36px', borderRadius: '50%', objectFit: 'cover' }}
                        />
                      ) : (
                        <span className="points-team-badge team-card__crest--emerald">
                          {getInitials(post.authorName)}
                        </span>
                      )}
                      <div>
                        <div className="request-row__title">{post.authorName}</div>
                        <div className="request-row__meta">
                          {post.authorRole} &bull; {formatPostTime(post.createdAt)}
                        </div>
                      </div>
                    </div>

                    <div style={{ display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
                      <span className="dash-badge dash-badge--neutral">
                        {POST_CATEGORIES.find((c) => c.value === post.category)?.label || post.category}
                      </span>
                      {user && user.id === post.authorId && (
                        <button
                          type="button"
                          className="btn btn-sm btn-secondary"
                          onClick={() => startEditPost(post)}
                          aria-label="Edit post"
                        >
                          <Pencil size={14} />
                        </button>
                      )}
                      {canDelete && (
                        <button
                          type="button"
                          className="btn btn-sm btn-secondary"
                          onClick={() => handleDeletePost(post.id)}
                          aria-label="Delete post"
                        >
                          <Trash2 size={14} />
                        </button>
                      )}
                    </div>
                  </div>

                  {editingPostId === post.id ? (
                    <div style={{ display: 'flex', flexDirection: 'column', gap: '0.6rem' }}>
                      <input
                        type="text"
                        value={editDraft.title}
                        onChange={(e) => setEditDraft((prev) => ({ ...prev, title: e.target.value }))}
                        placeholder="Headline (optional)"
                        className="teams-filter-select"
                      />
                      <textarea
                        rows={3}
                        value={editDraft.content}
                        onChange={(e) => setEditDraft((prev) => ({ ...prev, content: e.target.value }))}
                        className="auth-input"
                      />
                      <div style={{ display: 'flex', gap: '0.5rem', justifyContent: 'flex-end' }}>
                        <button
                          type="button"
                          className="btn btn-sm btn-secondary"
                          onClick={() => setEditingPostId(null)}
                        >
                          Cancel
                        </button>
                        <button
                          type="button"
                          className="btn btn-sm btn-primary"
                          onClick={() => handleSaveEdit(post.id)}
                        >
                          Save Changes
                        </button>
                      </div>
                    </div>
                  ) : (
                    <>
                      {post.title && <h3 style={{ margin: 0, fontSize: '1rem' }}>{post.title}</h3>}
                      <p style={{ margin: 0, whiteSpace: 'pre-wrap', lineHeight: 1.55 }}>{post.content}</p>
                      {post.imageUrl && (
                        <img
                          src={resolveUploadUrl(post.imageUrl)}
                          alt={post.title || 'Community post image'}
                          style={{ width: '100%', maxHeight: '360px', objectFit: 'cover', borderRadius: '10px' }}
                        />
                      )}
                    </>
                  )}

                  <div style={{ display: 'flex', gap: '0.6rem', flexWrap: 'wrap', alignItems: 'center' }}>
                    {post.relatedMatchId && (
                      <Link to={`/matches/${post.relatedMatchId}`} className="auth-link" style={{ fontSize: '0.85rem' }}>
                        View Tagged Match &rarr;
                      </Link>
                    )}
                    {post.relatedTeamId && (
                      <Link to={`/teams/${post.relatedTeamId}`} className="auth-link" style={{ fontSize: '0.85rem' }}>
                        View Tagged Team &rarr;
                      </Link>
                    )}
                  </div>

                  <div style={{ display: 'flex', gap: '0.6rem', alignItems: 'center', borderTop: '1px solid var(--border-subtle)', paddingTop: '0.6rem' }}>
                    <button
                      type="button"
                      className={`btn btn-sm ${post.likedByCurrentUser ? 'btn-primary' : 'btn-secondary'}`}
                      onClick={() => handleToggleLike(post.id)}
                      disabled={!isAuthenticated}
                    >
                      <Heart size={14} /> {post.likesCount || 0}
                    </button>
                    <button
                      type="button"
                      className="btn btn-sm btn-secondary"
                      onClick={() => setOpenComments((prev) => ({ ...prev, [post.id]: !prev[post.id] }))}
                    >
                      <MessageSquare size={14} /> {post.commentsCount || 0} Comments
                    </button>
                  </div>

                  {showComments && (
                    <div style={{ display: 'flex', flexDirection: 'column', gap: '0.6rem', paddingLeft: '0.75rem', borderLeft: '2px solid var(--border-subtle)' }}>
                      {(post.comments || []).map((c) => {
                        const canDeleteComment =
                          user && (user.id === c.authorId || String(user.accountRole || user.role || '').toUpperCase() === 'ADMIN');
                        return (
                          <div key={c.id} style={{ fontSize: '0.88rem', display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', gap: '0.5rem' }}>
                            <div>
                              <strong>{c.authorName}</strong>{' '}
                              <span className="team-card__summary" style={{ fontSize: '0.76rem' }}>
                                {formatPostTime(c.createdAt)}
                              </span>
                              <p style={{ margin: '0.2rem 0 0' }}>{c.content}</p>
                            </div>
                            {canDeleteComment && (
                              <button
                                type="button"
                                className="btn btn-sm btn-ghost"
                                onClick={() => handleDeleteComment(post.id, c.id)}
                                aria-label="Delete comment"
                              >
                                <Trash2 size={13} />
                              </button>
                            )}
                          </div>
                        );
                      })}

                      {isAuthenticated && (
                        <form onSubmit={(e) => handleAddComment(e, post.id)} style={{ display: 'flex', gap: '0.5rem' }}>
                          <input
                            type="text"
                            value={commentDrafts[post.id] || ''}
                            onChange={(e) =>
                              setCommentDrafts((prev) => ({ ...prev, [post.id]: e.target.value }))
                            }
                            placeholder="Write a comment..."
                            maxLength={600}
                            className="teams-filter-select"
                            style={{ flex: 1 }}
                          />
                          <button type="submit" className="btn btn-sm btn-primary">
                            Reply
                          </button>
                        </form>
                      )}
                    </div>
                  )}
                </article>
              );
            })}
          </div>
        )}
      </section>

      {loading ? (
        <LoadingSkeleton count={3} />
      ) : (
        <>
          {liveMatches.length > 0 && (
            <section className="dash-panel">
              <div className="dash-panel__header">
                <h2 className="dash-panel__title" style={{ display: 'flex', alignItems: 'center', gap: '0.45rem' }}>
                  <Radio size={17} /> Live Matches
                </h2>
              </div>
              <div className="request-list">
                {liveMatches.map((m) => (
                  <div key={m.id} className="request-row">
                    <div className="request-row__info">
                      <Link to={`/matches/${m.id}/live`} className="request-row__title">
                        {m.team1Name} vs {m.team2Name}
                      </Link>
                      <span className="request-row__meta">
                        {m.format} &bull; {m.venue}
                      </span>
                    </div>
                    <Link to={`/matches/${m.id}/live`} className="btn btn-sm btn-primary">
                      Watch Live
                    </Link>
                  </div>
                ))}
              </div>
            </section>
          )}

          {upcomingMatches.length > 0 && (
            <section className="dash-panel">
              <div className="dash-panel__header">
                <h2 className="dash-panel__title" style={{ display: 'flex', alignItems: 'center', gap: '0.45rem' }}>
                  <Calendar size={17} /> Upcoming Matches
                </h2>
              </div>
              <div className="request-list">
                {upcomingMatches.map((m) => (
                  <div key={m.id} className="request-row">
                    <div className="request-row__info">
                      <Link to={`/matches/${m.id}`} className="request-row__title">
                        {m.team1Name} vs {m.team2Name}
                      </Link>
                      <span className="request-row__meta">
                        {m.matchDate} {m.matchTime} &bull; {m.venue}
                      </span>
                    </div>
                    <span className="dash-badge dash-badge--neutral">{m.format}</span>
                  </div>
                ))}
              </div>
            </section>
          )}

          {completedMatches.length > 0 && (
            <section className="dash-panel">
              <div className="dash-panel__header">
                <h2 className="dash-panel__title" style={{ display: 'flex', alignItems: 'center', gap: '0.45rem' }}>
                  <Trophy size={17} /> Recent Results
                </h2>
              </div>
              <div className="request-list">
                {completedMatches.map((m) => (
                  <div key={m.id} className="request-row">
                    <div className="request-row__info">
                      <Link to={`/matches/${m.id}`} className="request-row__title">
                        {m.team1Name} vs {m.team2Name}
                      </Link>
                      <span className="request-row__meta">
                        {m.resultSummary || 'Completed'}
                      </span>
                    </div>
                    <span className="dash-badge">{m.format}</span>
                  </div>
                ))}
              </div>
            </section>
          )}

          {playerPerformances.length > 0 && (
            <section className="dash-panel">
              <div className="dash-panel__header">
                <h2 className="dash-panel__title" style={{ display: 'flex', alignItems: 'center', gap: '0.45rem' }}>
                  <Activity size={17} /> Favorite Player Performances
                </h2>
              </div>
              <div className="request-list">
                {playerPerformances.map((perf, idx) => (
                  <div key={`${perf.playerId}-${perf.matchId}-${idx}`} className="request-row">
                    <div className="request-row__info">
                      <Link to={`/players/${perf.playerId}`} className="request-row__title">
                        {perf.playerName}
                      </Link>
                      <Link to={`/matches/${perf.matchId}`} className="request-row__meta">
                        {perf.matchTitle}
                      </Link>
                    </div>
                    <div className="request-row__actions">
                      <span className="dash-badge">
                        {perf.runsScored}({perf.ballsFaced})
                      </span>
                      <span className="dash-badge dash-badge--neutral">
                        {perf.wicketsTaken}/{perf.runsConceded}
                      </span>
                    </div>
                  </div>
                ))}
              </div>
            </section>
          )}

          {tournamentUpdates.length > 0 && (
            <section className="dash-panel">
              <div className="dash-panel__header">
                <h2 className="dash-panel__title">Tournament Updates</h2>
              </div>
              <div className="request-list">
                {tournamentUpdates.map((t) => (
                  <div key={t.id} className="request-row">
                    <div className="request-row__info">
                      <span className="request-row__title">{t.title}</span>
                      <span className="request-row__meta">{t.message || t.description}</span>
                    </div>
                  </div>
                ))}
              </div>
            </section>
          )}

          {liveMatches.length === 0 &&
            upcomingMatches.length === 0 &&
            completedMatches.length === 0 &&
            playerPerformances.length === 0 &&
            tournamentUpdates.length === 0 && (
              <div className="dash-panel">
                <p className="team-card__summary">
                  No personalized match items for this filter yet. Follow teams, players, or tournaments to personalize your feed.
                </p>
              </div>
            )}
        </>
      )}
    </div>
  );
}
