const fs = require('fs');
const path = require('path');

const DATA_DIR = path.join(__dirname, 'data');

// Ensure database directory exists
if (!fs.existsSync(DATA_DIR)) {
  fs.mkdirSync(DATA_DIR, { recursive: true });
}

function getFilePath(collectionName) {
  return path.join(DATA_DIR, `${collectionName}.json`);
}

// Transactional atomic read
function readCollection(collectionName) {
  const filePath = getFilePath(collectionName);
  try {
    if (!fs.existsSync(filePath)) {
      return [];
    }
    const content = fs.readFileSync(filePath, 'utf8');
    return JSON.parse(content || '[]');
  } catch (error) {
    console.error(`Error reading collection ${collectionName}:`, error);
    return [];
  }
}

// Transactional atomic write using a temporary file to prevent corruption
function writeCollection(collectionName, data) {
  const filePath = getFilePath(collectionName);
  const tempPath = `${filePath}.tmp`;
  try {
    fs.writeFileSync(tempPath, JSON.stringify(data, null, 2), 'utf8');
    fs.renameSync(tempPath, filePath);
    return true;
  } catch (error) {
    console.error(`Error writing collection ${collectionName}:`, error);
    if (fs.existsSync(tempPath)) {
      try { fs.unlinkSync(tempPath); } catch (_) {}
    }
    return false;
  }
}

// Database helper functions
const db = {
  // Users
  getUsers: () => readCollection('users'),
  saveUsers: (users) => writeCollection('users', users),
  getUserById: (id) => readCollection('users').find(u => u.id === id),
  getUserByEmail: (email) => readCollection('users').find(u => u.email.toLowerCase() === email.toLowerCase()),
  createUser: (user) => {
    const users = readCollection('users');
    users.push(user);
    writeCollection('users', users);
    return user;
  },
  updateUser: (id, updateFn) => {
    const users = readCollection('users');
    const index = users.findIndex(u => u.id === id);
    if (index !== -1) {
      users[index] = updateFn(users[index]);
      writeCollection('users', users);
      return users[index];
    }
    return null;
  },

  // Activities
  getActivities: () => readCollection('activities'),
  saveActivities: (activities) => writeCollection('activities', activities),
  createActivity: (activity) => {
    const activities = readCollection('activities');
    activities.push(activity);
    // Sort activities by startTime descending (most recent first)
    activities.sort((a, b) => b.startTime - a.startTime);
    writeCollection('activities', activities);
    return activity;
  },
  deleteActivity: (id) => {
    const activities = readCollection('activities');
    const filtered = activities.filter(a => String(a.id) !== String(id));
    writeCollection('activities', filtered);
    return true;
  },
  likeActivity: (id, userId) => {
    const activities = readCollection('activities');
    const activity = activities.find(a => String(a.id) === String(id));
    if (activity) {
      if (!activity.likedBy) activity.likedBy = [];
      const index = activity.likedBy.indexOf(userId);
      if (index === -1) {
        activity.likedBy.push(userId);
        activity.likesCount = activity.likedBy.length;
      } else {
        activity.likedBy.splice(index, 1);
        activity.likesCount = activity.likedBy.length;
      }
      writeCollection('activities', activities);
      return activity;
    }
    return null;
  },
  commentOnActivity: (id, commentObj) => {
    const activities = readCollection('activities');
    const activity = activities.find(a => String(a.id) === String(id));
    if (activity) {
      if (!activity.comments) activity.comments = [];
      activity.comments.push(commentObj);
      activity.commentsCount = activity.comments.length;
      writeCollection('activities', activities);
      return activity;
    }
    return null;
  },

  // Challenges
  getChallenges: () => readCollection('challenges'),
  saveChallenges: (challenges) => writeCollection('challenges', challenges),
  createChallenge: (challenge) => {
    const challenges = readCollection('challenges');
    challenges.push(challenge);
    writeCollection('challenges', challenges);
    return challenge;
  },
  updateChallengeProgress: (id, userId, currentDistance, isCompleted) => {
    const challenges = readCollection('challenges');
    const challenge = challenges.find(c => c.id === id && c.userId === userId);
    if (challenge) {
      challenge.currentDistance = currentDistance;
      challenge.isCompleted = isCompleted;
      writeCollection('challenges', challenges);
      return challenge;
    }
    return null;
  },

  // Friends/Followers
  getFriends: () => readCollection('friends'),
  addFriend: (userId, friendId) => {
    const friends = readCollection('friends');
    const exists = friends.some(f => f.userId === userId && f.friendId === friendId);
    if (!exists) {
      friends.push({ userId, friendId, addedAt: Date.now() });
      writeCollection('friends', friends);
      return true;
    }
    return false;
  }
};

// Seed initial database state if empty
function seedDatabase() {
  // 1. Seed Users
  const users = db.getUsers();
  if (users.length === 0) {
    const hashedDefaultPassword = "$2a$10$T87sE9R7sE9R7sE9R7sE9OuK8Z87sE9R7sE9R7sE9R7sE9R7sE9R7"; // Mock pre-hashed password
    const defaultUser = {
      id: "current_user",
      name: "Ethan Brooks",
      email: "ethan.brooks@pathpace.com",
      password: hashedDefaultPassword,
      bio: "Passionate cyclist and commuter. Training for the Big Sur annual cycle sprint. 🚲",
      age: 29,
      gender: "Male",
      city: "San Francisco, CA",
      fitnessLevel: "Athletic",
      preferredActivity: "CYCLING",
      xp: 350,
      level: 3,
      isPremium: false,
      profilePhotoUrl: "",
      joinedAt: Date.now() - 86400000 * 10
    };
    db.createUser(defaultUser);
    console.log("Seeded default user Ethan Brooks.");
  }

  // 2. Seed Activities
  const activities = db.getActivities();
  if (activities.length === 0) {
    const defaultActivities = [
      {
        id: 1,
        userId: "current_user",
        userName: "Ethan Brooks",
        type: "CYCLING",
        startTime: Date.now() - 86400000 * 2, // 2 days ago
        durationSec: 4800, // 1h 20m
        distanceKm: 24.5,
        avgSpeedKmH: 18.3,
        caloriesBurned: 620,
        elevationGainM: 150.0,
        routePointsString: "37.7749,-122.4194;37.7849,-122.4094;37.7949,-122.4194;37.8049,-122.4294",
        title: "Scenic Golden Gate Cruise",
        privacy: "PUBLIC",
        likesCount: 8,
        likedBy: [],
        commentsCount: 2,
        comments: [
          { userName: "Coach Dave", text: "Incredible cadence Ethan! Keep it up.", timestamp: Date.now() - 86400000 * 2 + 10000 },
          { userName: "Rider Kate", text: "Windy today, great job pushing through!", timestamp: Date.now() - 86400000 * 2 + 20000 }
        ]
      },
      {
        id: 2,
        userId: "current_user",
        userName: "Ethan Brooks",
        type: "WALKING",
        startTime: Date.now() - 86400000, // Yesterday
        durationSec: 2400, // 40 mins
        distanceKm: 4.2,
        avgSpeedKmH: 6.3,
        caloriesBurned: 180,
        elevationGainM: 45.0,
        routePointsString: "37.7649,-122.4394;37.7699,-122.4354;37.7719,-122.4294",
        title: "Lunch Walk through Mission District",
        privacy: "PUBLIC",
        likesCount: 4,
        likedBy: [],
        commentsCount: 0,
        comments: []
      },
      {
        id: 3,
        userId: "current_user",
        userName: "Ethan Brooks",
        type: "CYCLING",
        startTime: Date.now() - 3600000 * 3, // 3 hours ago
        durationSec: 1800, // 30 mins
        distanceKm: 10.8,
        avgSpeedKmH: 21.6,
        caloriesBurned: 310,
        elevationGainM: 85.0,
        routePointsString: "37.7449,-122.4494;37.7499,-122.4454;37.7549,-122.4494",
        title: "Commute to Downtown Office",
        privacy: "PUBLIC",
        likesCount: 2,
        likedBy: [],
        commentsCount: 1,
        comments: [
          { userName: "Office Mate Sarah", text: "Ready for the meeting after this ride! 🚀", timestamp: Date.now() - 3600000 * 3 + 5000 }
        ]
      }
    ];
    db.saveActivities(defaultActivities);
    console.log("Seeded default activities.");
  }

  // 3. Seed Challenges
  const challenges = db.getChallenges();
  if (challenges.length === 0) {
    const defaultChallenges = [
      {
        id: "challenge_weekly_cycle",
        userId: "current_user",
        title: "Weekly Century Climb",
        description: "Cycle 50 total kilometers this week to level up your aerobic fitness stamina and earn the Climb Master badge.",
        targetDistance: 50.0,
        currentDistance: 35.3,
        deadline: Date.now() + 86400000 * 4,
        isCompleted: false,
        type: "DISTANCE_CYCLING",
        category: "CYCLING"
      },
      {
        id: "challenge_daily_walk",
        userId: "current_user",
        title: "Urban Explorer Streak",
        description: "Walk or run 10 kilometers to maintain your movement habit. Ideal for low-intensity recovery.",
        targetDistance: 10.0,
        currentDistance: 4.2,
        deadline: Date.now() + 86400000 * 2,
        isCompleted: false,
        type: "DISTANCE_WALKING",
        category: "WALKING"
      },
      {
        id: "challenge_global_ride",
        userId: "current_user",
        title: "Global Coast Rider Special",
        description: "Participate with riders worldwide to accumulate distance. Goal: 100km total cycling activity.",
        targetDistance: 100.0,
        currentDistance: 35.3,
        deadline: Date.now() + 86400000 * 12,
        isCompleted: false,
        type: "DISTANCE_CYCLING",
        category: "CYCLING"
      }
    ];
    db.saveChallenges(defaultChallenges);
    console.log("Seeded default challenges.");
  }
}

seedDatabase();

module.exports = db;
